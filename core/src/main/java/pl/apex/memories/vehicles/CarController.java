package pl.apex.memories.vehicles;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.Array;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.physics.CollisionWorld;

/**
 * Fizyka jazdy poloneza: model rowerowy z poślizgiem opon, przeniesieniem masy, skrzynią pięciobiegową,
 * sprzęgłem i krzywą momentu silnika. Wszystko przechodzi przez stan części:
 * zużyty silnik nie ciągnie, złe hamulce blokują koła, zdarte opony tracą przyczepność, a na deszczu
 * tył wychodzi. Silnik można zgasić, przekręcić i zatrzeć.
 */
public class CarController {
    // --- dane pojazdu (Polonez Caro 1.6) ---
    private static final float MASS = 1180f;
    private static final float IZ = 1900f;
    private static final float WHEELBASE = 2.51f;
    private static final float A_FRONT = 1.12f;
    private static final float B_REAR = WHEELBASE - A_FRONT;
    private static final float CG_HEIGHT = 0.52f;
    private static final float WHEEL_R = 0.29f;
    private static final float FINAL_DRIVE = 3.94f;
    private static final float[] GEARS = {-3.55f, 0f, 3.55f, 2.05f, 1.38f, 1.00f, 0.79f};
    private static final int GEAR_OFFSET = 1;
    private static final float IDLE_RPM = 850f;
    private static final float REDLINE = 5800f;
    private static final float PEAK_TORQUE = 112f;
    private static final float PEAK_RPM = 3000f;
    private static final float DRAG = 0.42f;
    private static final float ROLL = 14f;
    private static final float MAX_STEER = 0.52f;
    private static final float MAX_BRAKE = 9800f;

    /** Prędkość do przodu w m/s (ujemna = tyłem). Zgodność ze starym kodem. */
    public float speed;
    /** −1..1, dodatnie = w prawo. */
    public float steerInput;
    /** Pozostawione dla zgodności: dodatnie = gaz, ujemne = hamulec. */
    public float throttleInput;

    public float throttle;
    public float brake;
    public float handbrake;
    /** Bieg: −1 = wsteczny, 0 = luz, 1–5. */
    public int gear = 1;
    public boolean autoGearbox = true;

    private float vx;
    private float vy;
    private float omega;
    private float rpm = IDLE_RPM;
    private float steer;
    private float clutch;
    private float slipFront;
    private float slipRear;
    private float wheelLock;
    private float shiftCooldown;
    private float reverseHold;
    private float drivePedal;
    private float brakePedal;
    private float crashCooldown;
    private float warnCooldown;
    private boolean stalled;

    public void reset() {
        vx = 0f;
        vy = 0f;
        omega = 0f;
        speed = 0f;
        steer = 0f;
        throttle = 0f;
        brake = 0f;
        handbrake = 0f;
        gear = 1;
        rpm = IDLE_RPM;
        stalled = false;
    }

    // --- odczyty dla wskaźników i dźwięku ---

    public float rpm() {
        return rpm;
    }

    /** Ile wciśnięty jest „gaz" z punktu widzenia silnika (na wstecznym to drugi pedał). */
    public float enginePedal() {
        return drivePedal;
    }

    public float rpmNorm() {
        return MathUtils.clamp((rpm - IDLE_RPM * 0.5f) / (REDLINE - IDLE_RPM * 0.5f), 0f, 1.1f);
    }

    public float speedKmh() {
        return Math.abs(speed) * 3.6f;
    }

    public int gearDisplay() {
        return gear;
    }

    public float lateralSlip() {
        return Math.max(slipFront, slipRear);
    }

    public float wheelLock() {
        return wheelLock;
    }

    public boolean justStalled() {
        boolean s = stalled;
        stalled = false;
        return s;
    }

    /** Oko kierowcy: fotel z lewej, za kierownicą. */
    public void driverEye(Vector3 out, CarState car) {
        float c = MathUtils.cos(car.heading);
        float s = MathUtils.sin(car.heading);
        float fx = c;
        float fz = -s;
        float lx = -s;
        float lz = -c;
        out.set(car.x + fx * 0.12f + lx * 0.36f, 1.14f, car.z + fz * 0.12f + lz * 0.36f);
    }

    public float steerAngle() {
        return steer;
    }

    // --- bieg i rozruch ---

    public void shiftUp() {
        if (shiftCooldown > 0f) {
            return;
        }
        if (gear < 5) {
            gear++;
            shiftCooldown = 0.35f;
            clutch = 0f;
        }
    }

    public void shiftDown() {
        if (shiftCooldown > 0f) {
            return;
        }
        if (gear > -1) {
            gear--;
            shiftCooldown = 0.35f;
            clutch = 0f;
        }
    }

    /**
     * W automacie wybiera kierunek jazdy (D/R). Zmiana jest dozwolona dopiero po zatrzymaniu,
     * żeby przypadkowe dotknięcie przycisku nie wrzuciło wstecznego przy dużej prędkości.
     */
    public boolean toggleAutomaticDirection() {
        if (!autoGearbox || Math.abs(vx) > 0.45f || Math.abs(vy) > 0.6f) {
            return false;
        }
        gear = gear == -1 ? 1 : -1;
        throttle = 0f;
        brake = 0f;
        drivePedal = 0f;
        brakePedal = 0f;
        clutch = 1f;
        shiftCooldown = 0.18f;
        return true;
    }

    public boolean isReverseSelected() {
        return gear == -1;
    }

    public void setAutomatic(boolean enabled) {
        if (enabled == autoGearbox) {
            return;
        }
        if (enabled) {
            // D jest domyślnym trybem automatu. Wsteczny wybiera się osobno na postoju.
            gear = 1;
            reverseHold = 0f;
        } else if (gear < 1) {
            gear = 1;
        }
        autoGearbox = enabled;
        clutch = enabled ? 1f : 0f;
        shiftCooldown = 0.25f;
    }

    /** Próba odpalenia: akumulator, instalacja i układ paliwowy decydują, czy zapali. */
    public boolean tryStart(GameContext ctx) {
        CarState car = ctx.state.car;
        car.normalize();
        if (!car.assembly.readyToRun()) {
            ctx.toast(Lang.pick("Silnik nie jest kompletny albo mocowania są niedokręcone. Sprawdź podzespoły pod maską.",
                    "The engine is incomplete or fasteners are loose. Check the components under the bonnet."));
            return false;
        }
        if (car.fuel <= 0f) {
            ctx.toast(Lang.pick("Brak paliwa.", "Out of fuel."));
            return false;
        }
        float p = car.eff(CarPart.BATTERY) * (0.4f + 0.6f * car.eff(CarPart.ELECTRICAL))
                * (0.5f + 0.5f * car.eff(CarPart.FUEL));
        p = Math.min(0.97f, p * 1.4f);
        if (ctx.rng.nextFloat() < p) {
            car.engineOn = true;
            rpm = IDLE_RPM * 1.2f;
            ctx.toast(Lang.pick("Silnik zapalił.", "The engine started."));
            return true;
        }
        car.cond[CarPart.BATTERY.ordinal()] = Math.max(0f, car.cond[CarPart.BATTERY.ordinal()] - 0.012f);
        ctx.toast(Lang.pick("Rozrusznik kręci, ale silnik nie zapala. Spróbuj jeszcze raz.",
                "The starter turns but the engine does not catch. Try again."));
        return false;
    }

    private static float torqueAt(float r) {
        float x = (r - PEAK_RPM) / 2600f;
        float f = 1f - x * x * 0.85f;
        if (r < 700f) {
            f *= r / 700f;
        }
        if (r > REDLINE) {
            f *= Math.max(0f, 1f - (r - REDLINE) / 600f);
        }
        return Math.max(0f, f) * PEAK_TORQUE;
    }

    private float ratio() {
        return GEARS[gear + GEAR_OFFSET];
    }

    // --- krok symulacji ---

    public void update(GameContext ctx, CollisionWorld world, float dt) {
        // Zgodność ze starym sterowaniem: throttleInput dodatni = gaz, ujemny = hamulec.
        if (throttleInput > 0.02f) {
            throttle = Math.max(throttle, throttleInput);
        } else if (throttleInput < -0.02f) {
            brake = Math.max(brake, -throttleInput);
        }
        throttleInput = 0f;
        throttle = MathUtils.clamp(throttle, 0f, 1f);
        brake = MathUtils.clamp(brake, 0f, 1f);
        handbrake = MathUtils.clamp(handbrake, 0f, 1f);

        if (!(dt > 0f) || Float.isInfinite(dt) || Float.isNaN(dt)) {
            return;
        }
        // Stały krok ogranicza poślizg numeryczny po spadku FPS i na wolniejszych telefonach.
        float frameDt = Math.min(dt, 0.25f);
        int steps = Math.max(1, (int) Math.ceil(frameDt / (1f / 60f)));
        float stepDt = frameDt / steps;
        for (int i = 0; i < steps; i++) {
            updateStep(ctx, world, stepDt);
        }
    }

    private void updateStep(GameContext ctx, CollisionWorld world, float dt) {
        CarState car = ctx.state.car;
        car.normalize();
        float eng = car.eff(CarPart.ENGINE);
        float gbx = car.eff(CarPart.GEARBOX);
        float clu = car.eff(CarPart.CLUTCH);
        float brk = car.eff(CarPart.BRAKES);
        float susp = car.eff(CarPart.SUSPENSION);
        float tyres = car.eff(CarPart.TYRES);
        float cool = car.eff(CarPart.COOLING);
        boolean rain = ctx.isRaining();

        shiftCooldown = Math.max(0f, shiftCooldown - dt);
        crashCooldown = Math.max(0f, crashCooldown - dt);
        warnCooldown = Math.max(0f, warnCooldown - dt);

        // D/R jest wybierane osobnym przyciskiem, a gaz i hamulec mają zawsze tę samą logikę.
        // Zapobiegało to staremu zachowaniu, w którym automat wymagał trzymania hamulca, by cofać.
        float vxAbs = Math.abs(vx);
        drivePedal = throttle;
        brakePedal = brake;

        steer += (steerInput * MAX_STEER - steer) * Math.min(1f, dt * 7f);
        float delta = -steer / (1f + Math.abs(vx) * 0.045f);

        // --- napęd ---
        float ratio = ratio();
        float wheelRpm = ratio == 0f ? 0f
                : Math.abs(vx) / (MathUtils.PI2 * WHEEL_R) * Math.abs(ratio) * FINAL_DRIVE * 60f;
        if (!car.engineOn) {
            rpm += (0f - rpm) * Math.min(1f, dt * 2.2f);
            throttle = 0f;
        } else if (ratio == 0f) {
            float free = IDLE_RPM + drivePedal * (REDLINE - IDLE_RPM);
            rpm += (free - rpm) * Math.min(1f, dt * 3.4f);
            clutch = 0f;
        } else if (autoGearbox) {
            // Automat ma konwerter momentu: silnik nie gaśnie na światłach, a auto pełznie na jałowym.
            clutch = 1f;
            float free = IDLE_RPM + drivePedal * 900f;
            float coupling = MathUtils.clamp(vxAbs / 3.2f, 0f, 0.82f);
            float target = MathUtils.lerp(Math.max(IDLE_RPM, free),
                    Math.max(wheelRpm, IDLE_RPM * 0.72f), coupling);
            rpm += (target - rpm) * Math.min(1f, dt * 5.5f);
        } else {
            // Manual: sprzęgło angażuje się stopniowo i można zdławić silnik przy ruszaniu.
            clutch += (1f - clutch) * Math.min(1f, dt * 2.4f * (0.4f + 0.6f * clu));
            float locked = Math.max(wheelRpm, 0f);
            float free = IDLE_RPM + drivePedal * 900f;
            float blend = MathUtils.clamp((locked - 220f) / 520f, 0f, 1f) * clutch;
            float target = MathUtils.lerp(Math.max(IDLE_RPM * 0.7f, free), Math.max(locked, IDLE_RPM * 0.45f), blend);
            rpm += (target - rpm) * Math.min(1f, dt * 7f);
            if (locked < 300f && drivePedal < 0.12f && vxAbs < 1.2f && clutch > 0.75f && brakePedal > 0.3f) {
                car.engineOn = false;
                stalled = true;
                rpm = 0f;
                ctx.toast(Lang.pick("Zgasłeś. Wrzuć luz i odpal jeszcze raz.", "You stalled it. Find neutral and restart."));
            }
        }
        rpm = MathUtils.clamp(rpm, 0f, REDLINE + 450f);

        float drive = 0f;
        if (car.engineOn && ratio != 0f && car.fuel > 0f) {
            float torque = torqueAt(rpm) * Math.max(drivePedal, 0.055f) * (0.35f + 0.65f * eng)
                    * (0.55f + 0.45f * car.assembly.powerFactor());
            float engage = MathUtils.clamp((rpm - 420f) / 380f, 0f, 1f);
            if (!autoGearbox) {
                engage *= (0.3f + 0.7f * clu) * clutch;
            } else if (shiftCooldown > 0f) {
                engage *= 0.82f; // krótka przerwa momentu przy automatycznej zmianie biegu
            }
            drive = torque * Math.abs(ratio) * FINAL_DRIVE * (0.75f + 0.2f * gbx) / WHEEL_R * engage;
            drive *= ratio < 0f ? -1f : 1f;
        }
        // hamowanie silnikiem
        if (car.engineOn && ratio != 0f && drivePedal < 0.05f) {
            drive -= Math.signum(vx) * 320f * (0.4f + 0.6f * clutch);
        }

        // automat: zmienia bieg jak kierowca, który słucha silnika
        if (autoGearbox && car.engineOn && gear > 0 && shiftCooldown <= 0f) {
            if (rpm > 4450f && gear < 5) {
                shiftUp();
            } else if (rpm < 1650f && gear > 1) {
                shiftDown();
            }
        }

        // --- przyczepność ---
        float mu = (0.78f + 0.5f * tyres) * (rain ? 0.66f : 1f);
        float totalLoad = MASS * 9.81f;
        float ax = (drive - Math.signum(vx) * (brakePedal * MAX_BRAKE * (0.25f + 0.75f * brk))) / MASS;
        float transfer = MathUtils.clamp(ax * CG_HEIGHT / WHEELBASE * MASS, -totalLoad * 0.3f, totalLoad * 0.3f);
        float loadF = totalLoad * B_REAR / WHEELBASE - transfer;
        float loadR = totalLoad * A_FRONT / WHEELBASE + transfer;
        loadF = Math.max(totalLoad * 0.15f, loadF);
        loadR = Math.max(totalLoad * 0.15f, loadR);

        float vxs = Math.max(Math.abs(vx), 1.6f) * Math.signum(vx == 0f ? 1f : vx);
        float alphaF = MathUtils.atan2(vy + A_FRONT * omega, Math.abs(vxs)) - delta * Math.signum(vxs);
        float alphaR = MathUtils.atan2(vy - B_REAR * omega, Math.abs(vxs));
        float cf = 48000f * (0.55f + 0.45f * susp);
        float cr = 54000f * (0.55f + 0.45f * susp);
        float maxF = mu * loadF;
        float maxR = mu * loadR * (1f - handbrake * 0.75f);
        float fyf = MathUtils.clamp(-cf * alphaF, -maxF, maxF);
        float fyr = MathUtils.clamp(-cr * alphaR, -maxR, maxR);
        slipFront = Math.min(1f, Math.abs(cf * alphaF) / Math.max(1f, maxF));
        slipRear = Math.min(1f, Math.abs(cr * alphaR) / Math.max(1f, maxR));

        // koło blokuje się, gdy hamujesz mocniej, niż trzyma opona (w 2002 r. w polonezie nie ma ABS)
        float brakeForce = brakePedal * MAX_BRAKE * (0.25f + 0.75f * brk) + handbrake * 4200f;
        float maxLong = mu * totalLoad;
        wheelLock = brakeForce > maxLong * 0.95f && Math.abs(vx) > 1f ? Math.min(1f, brakeForce / maxLong - 0.95f) * 4f : 0f;
        if (brakeForce > maxLong) {
            brakeForce = maxLong;
        }
        float drag = DRAG * vx * Math.abs(vx) + ROLL * vx;
        float fx = drive - Math.signum(vx) * brakeForce - drag;
        if (Math.abs(vx) < 0.35f && drivePedal < 0.05f && brakeForce > 10f) {
            vx = 0f;
            fx = 0f;
        }

        float accX = fx / MASS + vy * omega;
        float accY = (fyf * MathUtils.cos(delta) + fyr) / MASS - vx * omega;
        float accOmega = (A_FRONT * fyf * MathUtils.cos(delta) - B_REAR * fyr) / IZ;
        vx += accX * dt;
        vy += accY * dt;
        omega += accOmega * dt;
        // przy małej prędkości opony się nie ślizgają — auto skręca tak, jak stoją koła
        float kinematic = vx * (float) Math.tan(delta) / WHEELBASE;
        float lowSpeed = MathUtils.clamp(1f - Math.abs(vx) / 5.5f, 0f, 1f);
        if (lowSpeed > 0f) {
            omega = MathUtils.lerp(omega, kinematic, lowSpeed * Math.min(1f, dt * 9f));
            vy *= 1f - lowSpeed * Math.min(1f, dt * 6f);
        }
        // tłumienie, żeby auto nie kręciło się bez końca
        vy *= 1f - Math.min(0.6f, dt * 2.4f);
        omega *= 1f - Math.min(0.6f, dt * 1.2f);
        if (Math.abs(vx) < 0.05f) {
            vy *= 0.5f;
            omega *= 0.5f;
        }
        speed = vx;

        // --- położenie w świecie ---
        car.heading += omega * dt;
        float c = MathUtils.cos(car.heading);
        float s = MathUtils.sin(car.heading);
        float fwdX = c;
        float fwdZ = -s;
        float leftX = -s;
        float leftZ = -c;
        float stepX = (vx * fwdX + vy * leftX) * dt;
        float stepZ = (vx * fwdZ + vy * leftZ) * dt;
        car.x += stepX;
        car.z += stepZ;
        collide(ctx, world, car, fwdX, fwdZ);

        // --- paliwo, temperatura, zużycie ---
        float dist = (float) Math.sqrt(stepX * stepX + stepZ * stepZ);
        if (car.engineOn) {
            float perM = 0.000085f * (1.7f - eng) * (2f - car.eff(CarPart.FUEL));
            car.fuel -= dist * perM + (0.00016f + 0.0005f * drivePedal) * dt;
            if (car.fuel <= 0f) {
                car.fuel = 0f;
                car.engineOn = false;
                ctx.toast(Lang.pick("Skończyło się paliwo!", "Out of fuel!"));
            }
            float heat = (0.003f + 0.011f * drivePedal + 0.004f * rpmNorm()) * (1.35f - cool);
            float cooling = 0.008f * (0.2f + Math.abs(vx) / 15f);
            car.temp = Math.max(0f, car.temp + (heat - cooling) * dt);
            if (car.temp > 0.85f && warnCooldown <= 0f) {
                ctx.toast(Lang.pick("Wskazówka temperatury w czerwonym polu! Zwolnij albo zgaś silnik.",
                        "The temperature needle is in the red! Slow down or switch off."));
                warnCooldown = 8f;
            }
            if (car.temp > 1f) {
                car.cond[CarPart.ENGINE.ordinal()] = Math.max(0f, car.cond[CarPart.ENGINE.ordinal()] - 0.02f * dt);
            }
            if (car.temp > 1.12f) {
                car.engineOn = false;
                ctx.toast(Lang.pick("Silnik zgasł od przegrzania. Zagląda się pod maskę.", "The engine died from overheating. Time to look under the bonnet."));
            }
            if (rpm > REDLINE && warnCooldown <= 0f) {
                car.cond[CarPart.ENGINE.ordinal()] = Math.max(0f, car.cond[CarPart.ENGINE.ordinal()] - 0.004f);
                ctx.toast(Lang.pick("Przekręcasz silnik!", "You are over-revving the engine!"));
                warnCooldown = 5f;
            }
        } else {
            car.temp = Math.max(0f, car.temp - 0.01f * dt);
        }
        if (dist > 0f) {
            String failure = car.wear(dist / 1000f, ctx.rng);
            // poślizgi i blokowanie kół zdzierają opony, hamowanie klocki
            car.cond[CarPart.TYRES.ordinal()] = Math.max(0f,
                    car.cond[CarPart.TYRES.ordinal()] - (slipFront + slipRear) * dist * 0.00004f - wheelLock * dist * 0.00008f);
            car.cond[CarPart.BRAKES.ordinal()] = Math.max(0f, car.cond[CarPart.BRAKES.ordinal()] - brakePedal * dist * 0.000016f);
            car.cond[CarPart.CLUTCH.ordinal()] = Math.max(0f, car.cond[CarPart.CLUTCH.ordinal()] - (1f - clutch) * dt * 0.00012f);
            if (failure != null) {
                ctx.toast(Lang.pick("Nagła awaria: ", "Sudden failure: ") + failure + "!");
            }
        }
    }

    private void collide(GameContext ctx, CollisionWorld world, CarState car, float fwdX, float fwdZ) {
        Array<BoundingBox> solids = world.getSolids();
        float r = 1.0f;
        for (int pass = 0; pass < 2; pass++) {
            float off = pass == 0 ? 1.3f : -1.3f;
            float px = car.x + fwdX * off;
            float pz = car.z + fwdZ * off;
            for (int i = 0; i < solids.size; i++) {
                BoundingBox b = solids.get(i);
                if (b.max.y < 0.3f || b.min.y > 1.4f) {
                    continue;
                }
                float cx = MathUtils.clamp(px, b.min.x, b.max.x);
                float cz = MathUtils.clamp(pz, b.min.z, b.max.z);
                float dx = px - cx;
                float dz = pz - cz;
                float d2 = dx * dx + dz * dz;
                if (d2 < r * r) {
                    float d = (float) Math.sqrt(d2);
                    float nx;
                    float nz;
                    float push;
                    if (d > 1e-4f) {
                        nx = dx / d;
                        nz = dz / d;
                        push = r - d;
                    } else {
                        nx = px < (b.min.x + b.max.x) / 2f ? -1f : 1f;
                        nz = 0f;
                        push = r;
                    }
                    car.x += nx * push;
                    car.z += nz * push;
                    px += nx * push;
                    pz += nz * push;
                    crash(ctx, car);
                }
            }
        }
    }

    private void crash(GameContext ctx, CarState car) {
        float impact = (float) Math.sqrt(vx * vx + vy * vy);
        if (impact > 2.5f && crashCooldown <= 0f) {
            crashCooldown = 0.6f;
            car.cond[CarPart.BODY.ordinal()] = Math.max(0f, car.cond[CarPart.BODY.ordinal()] - impact * 0.012f);
            car.cond[CarPart.SUSPENSION.ordinal()] = Math.max(0f, car.cond[CarPart.SUSPENSION.ordinal()] - impact * 0.004f);
            if (impact > 9f) {
                ctx.state.health = Math.max(0f, ctx.state.health - (impact - 9f) * 3f);
                ctx.toast(Lang.pick("Poważne uderzenie! Jesteś poobijany.", "A heavy impact! You are hurt."));
                if (impact > 14f) {
                    car.engineOn = false;
                }
            } else {
                ctx.toast(Lang.pick("Uderzyłeś w przeszkodę.", "You hit an obstacle."));
            }
        }
        vx = -vx * 0.22f;
        vy = -vy * 0.3f;
        omega *= 0.4f;
        speed = vx;
    }
}
