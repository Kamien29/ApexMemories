package pl.apex.memories.screens;

import java.util.Iterator;
import java.util.Random;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalShadowLight;
import com.badlogic.gdx.graphics.g3d.environment.PointLight;
import com.badlogic.gdx.graphics.g3d.utils.DepthShaderProvider;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Align;

import pl.apex.memories.audio.Ambience;
import pl.apex.memories.audio.AudioOut;
import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.game.Quality;
import pl.apex.memories.game.Toast;
import pl.apex.memories.game.Weather;
import pl.apex.memories.input.TouchControls;
import pl.apex.memories.interaction.InteractionSystem;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.physics.CollisionWorld;
import pl.apex.memories.player.PlayerController;
import pl.apex.memories.quest.JournalPanel;
import pl.apex.memories.quest.QuestSystem;
import pl.apex.memories.render.PostFx;
import pl.apex.memories.save.SaveManager;
import pl.apex.memories.ui.MapPanel;
import pl.apex.memories.ui.MenuPanel;
import pl.apex.memories.ui.Minimap;
import pl.apex.memories.ui.Panel;
import pl.apex.memories.ui.PhonePanel;
import pl.apex.memories.ui.StoragePanel;
import pl.apex.memories.ui.Ui;
import pl.apex.memories.vehicles.CarInterior;
import pl.apex.memories.vehicles.CarPart;
import pl.apex.memories.vehicles.CarState;
import pl.apex.memories.vehicles.DashboardHud;
import pl.apex.memories.world.ModelLibrary;
import pl.apex.memories.world.Models;
import pl.apex.memories.world.Prop;
import pl.apex.memories.world.Textures;
import pl.apex.memories.world.WorldArea;

/** Ekran rozgrywki: pętla gry, światło i cienie, shader obrazu, pogoda, jazda, HUD i spięcie systemów. */
public class GameScreen implements Screen {
    private final ModelBatch modelBatch = new ModelBatch();
    private final Environment environment = new Environment();
    private final ColorAttribute ambient = new ColorAttribute(ColorAttribute.AmbientLight, 0.4f, 0.4f, 0.4f, 1f);
    private final ColorAttribute fog = new ColorAttribute(ColorAttribute.Fog, 0.5f, 0.6f, 0.7f, 1f);
    private final DirectionalLight sun = new DirectionalLight();
    private final PointLight lamp = new PointLight();
    private final TouchControls controls = new TouchControls();
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector2 look = new Vector2();
    private final Matrix4 screenProjection = new Matrix4();
    private final Vector3 eye = new Vector3();
    private final Vector3 dir = new Vector3();
    private final Vector3 tmp = new Vector3();
    private final Color tint = new Color();

    private final GameContext ctx;
    private final Ui ui;
    private final BitmapFont font;
    private final Ambience ambience;
    private final CarInterior interior;
    private final WorldArea world;
    private PostFx post;
    private DirectionalShadowLight shadowLight;
    private ModelBatch shadowBatch;

    private TextButton basketBtn;
    private TextButton stowBtn;
    private TextButton dropBtn;
    private TextButton engineBtn;
    private TextButton gasBtn;
    private TextButton brakeBtn;
    private TextButton gearUpBtn;
    private TextButton gearDownBtn;
    private TextButton handbrakeBtn;
    private TextButton exitCarBtn;
    private TextButton gearboxBtn;
    private Table driveHud;

    private final Vector3[] stars = new Vector3[70];
    private final float[] dropX = new float[200];
    private final float[] dropY = new float[200];
    private float rain;
    private float clockAcc;
    private float questTimer;
    private float lookYaw;
    private float lookPitch;
    private boolean hungerWarned;
    private boolean energyWarned;

    public GameScreen() {
        GameState state = SaveManager.load();
        if (state == null) {
            state = new GameState();
        }
        ui = new Ui();
        font = ui.font;
        ctx = new GameContext(state, ui, new AudioOut());
        ambience = new Ambience();
        ctx.ambience = ambience;
        ctx.player = new PlayerController(new CollisionWorld(), 0f, 0f, 0f);
        ctx.player.setFar(ctx.quality.farPlane);
        ctx.interaction = new InteractionSystem();

        world = new WorldArea(ctx);
        ctx.area = world;
        ctx.player.setWorld(world.collision);
        if (state.hasPosition && state.savedX > WorldArea.mapWest() && state.savedX < WorldArea.mapEast()
                && state.savedZ > WorldArea.mapNorth() && state.savedZ < WorldArea.mapSouth()) {
            ctx.player.teleport(state.savedX, state.savedZ, 0f);
        } else {
            ctx.player.teleport(world.startX(), world.startZ(), 0f);
        }
        world.refreshAllNpcs(ctx);
        interior = new CarInterior();

        environment.set(ambient);
        environment.set(fog);
        try {
            shadowLight = new DirectionalShadowLight(1024, 1024, 75f, 75f, 1f, 170f);
            shadowLight.set(0.7f, 0.68f, 0.62f, -0.4f, -0.9f, -0.35f);
            shadowBatch = new ModelBatch(new DepthShaderProvider());
            environment.add(shadowLight);
        } catch (Throwable t) {
            Gdx.app.error("Apex", "Cienie niedostępne na tym urządzeniu", t);
            shadowLight = null;
            environment.add(sun.set(0.6f, 0.58f, 0.52f, -0.4f, -0.9f, -0.35f));
        }
        environment.add(lamp.set(1f, 0.9f, 0.7f, 0f, 2.3f, 0f, 6f));

        Random sr = new Random(7);
        for (int i = 0; i < stars.length; i++) {
            stars[i] = new Vector3(sr.nextFloat() * 2f - 1f, 0.15f + sr.nextFloat() * 0.85f, sr.nextFloat() * 2f - 1f).nor();
        }
        for (int i = 0; i < dropX.length; i++) {
            dropX[i] = MathUtils.random(Gdx.graphics.getWidth());
            dropY[i] = MathUtils.random(Gdx.graphics.getHeight());
        }
        buildHud();
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        ctx.toast(Lang.pick("Radom, Michałów, wrzesień 2002. Królewska 1, parter, u rodziców. Stara gitara bez struny B, 350 zł i marzenie o własnym zespole.",
                "Radom, Michałów estate, September 2002. Królewska 1, ground floor, at your parents'. An old guitar with no B string, 350 zł and a dream of your own band."));
    }

    private void buildHud() {
        float u = ui.u;
        Table top = new Table();
        top.setFillParent(true);
        top.top().right().pad(u * 0.1f);
        top.add(ui.btn(Lang.pick("PLECAK", "BAG"), () -> ctx.open(new StoragePanel(ctx, false)))).pad(3f);
        top.add(ui.btn(Lang.pick("TEL", "PHONE"), () -> ctx.open(new PhonePanel(ctx)))).pad(3f);
        top.add(ui.btn(Lang.pick("MAPA", "MAP"), () -> ctx.open(new MapPanel(ctx)))).pad(3f);
        top.add(ui.btn(Lang.pick("DZIENNIK", "JOURNAL"), () -> ctx.open(new JournalPanel(ctx)))).pad(3f);
        top.add(ui.btn("MENU", () -> ctx.open(new MenuPanel(ctx)))).pad(3f);
        ui.stage.addActor(top);

        ui.hud.bottom().right().padRight(u * 3.3f).padBottom(u * 0.5f);
        basketBtn = ui.btn(Lang.pick("DO KOSZYKA", "TO BASKET"), () -> {
            Prop h = ctx.interaction.getHeld();
            if (h != null && h.forSale) {
                ctx.shopping.addToBasket(ctx, h);
            }
        });
        stowBtn = ui.btn(Lang.pick("DO PLECAKA", "TO BACKPACK"), () -> ctx.interaction.stow(ctx));
        dropBtn = ui.btn(Lang.pick("ODŁÓŻ", "PUT DOWN"), () -> ctx.interaction.drop());
        ui.hud.add(basketBtn).pad(4f);
        ui.hud.add(stowBtn).pad(4f);
        ui.hud.add(dropBtn).pad(4f);

        // sterowanie jazdą
        driveHud = new Table();
        driveHud.setFillParent(true);
        driveHud.bottom().right().padRight(u * 0.3f).padBottom(u * 0.4f);
        engineBtn = ui.btn(Lang.pick("ODPAL", "START"), () -> {
            CarState car = ctx.state.car;
            if (car.engineOn) {
                car.engineOn = false;
            } else {
                ctx.carCtl.tryStart(ctx);
            }
        });
        gearUpBtn = ui.btn("BIEG +", () -> ctx.carCtl.shiftUp());
        gearDownBtn = ui.btn("BIEG -", () -> {
            if (ctx.carCtl.autoGearbox) {
                if (!ctx.carCtl.toggleAutomaticDirection()) {
                    ctx.toast(Lang.pick("Zatrzymaj samochód, aby zmienić D/R.", "Stop the car before switching D/R."));
                }
            } else {
                ctx.carCtl.shiftDown();
            }
        });
        gearboxBtn = ui.btn(Lang.pick("SKRZYNIA", "GEARBOX"), () ->
                ctx.carCtl.setAutomatic(!ctx.carCtl.autoGearbox));
        handbrakeBtn = ui.btn(Lang.pick("RĘCZNY", "HANDBRAKE"), () -> {
        });
        gasBtn = ui.btn(Lang.pick("GAZ", "GAS"), () -> {
        });
        brakeBtn = ui.btn(Lang.pick("HAMULEC", "BRAKE"), () -> {
        });
        exitCarBtn = ui.btn(Lang.pick("WYSIĄDŹ", "GET OUT"), this::exitCar);
        Table small = new Table();
        small.defaults().pad(3f);
        small.add(exitCarBtn).row();
        small.add(engineBtn).row();
        small.add(gearUpBtn).row();
        small.add(gearDownBtn).row();
        small.add(gearboxBtn).row();
        small.add(handbrakeBtn).row();
        driveHud.add(small).bottom().padRight(u * 0.2f);
        Table pedals = new Table();
        pedals.defaults().pad(4f);
        pedals.add(brakeBtn).width(u * 1.5f).height(u * 1.5f);
        pedals.add(gasBtn).width(u * 1.7f).height(u * 1.9f);
        driveHud.add(pedals).bottom();
        ui.stage.addActor(driveHud);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(new InputMultiplexer(ui.stage, controls));
    }

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, 1f / 30f);
        boolean modal = ui.isModal();
        controls.setEnabled(!modal);
        controls.consumeLook(look);

        if (modal) {
            controls.consumeInteract();
            Panel p = ui.current();
            if (p != null) {
                p.update(dt);
            }
        } else {
            clockAcc += dt;
            while (clockAcc >= 1f) {
                clockAcc -= 1f;
                ctx.advance(1);
            }
            if (ctx.driving) {
                updateDriving(dt);
            } else {
                updateWalking(dt);
            }
            ctx.area.update(ctx, dt);
            checkNeeds();
        }
        updateSystems(dt, modal);
        updateButtons(modal);

        draw3d(dt);
        drawHud(dt, modal);
        ui.stage.act(dt);
        ui.stage.draw();
    }

    // --- aktualizacja ---

    private void updateWalking(float dt) {
        Prop held = ctx.interaction.getHeld();
        float load = (held != null ? held.weightKg() : 0f) + ctx.state.inventory.weight() * 0.5f;
        float speed = Math.max(0.45f, 1f / (1f + load / 30f));
        ctx.player.update(dt, controls.getMoveX(), controls.getMoveY(), look.x, look.y, speed);
        if (controls.consumeInteract()) {
            ctx.interaction.primary(ctx);
        }
        ctx.interaction.update(ctx, ctx.player.getCamera());
    }

    private void updateDriving(float dt) {
        CarState car = ctx.state.car;
        ctx.carCtl.steerInput = controls.getMoveX();
        ctx.carCtl.throttle = gasBtn.isPressed() ? 1f : Math.max(0f, controls.getMoveY());
        ctx.carCtl.brake = brakeBtn.isPressed() ? 1f : Math.max(0f, -controls.getMoveY());
        ctx.carCtl.handbrake = handbrakeBtn.isPressed() ? 1f : 0f;
        ctx.carCtl.throttleInput = 0f;
        ctx.carCtl.update(ctx, ctx.area.collision, dt);
        interior.update(car, ctx.carCtl.steerAngle() / 0.52f);

        lookYaw = MathUtils.clamp(lookYaw - look.x * 0.2f, -120f, 120f);
        lookPitch = MathUtils.clamp(lookPitch - look.y * 0.15f, -45f, 40f);
        ctx.carCtl.driverEye(eye, car);
        float rough = (1f - car.eff(CarPart.SUSPENSION)) * 0.03f * Math.min(1f, Math.abs(ctx.carCtl.speed) / 10f);
        eye.y += (MathUtils.random() - 0.5f) * rough;
        float yaw = car.heading + lookYaw * MathUtils.degreesToRadians;
        float p = lookPitch * MathUtils.degreesToRadians;
        dir.set(MathUtils.cos(yaw) * MathUtils.cos(p), MathUtils.sin(p), -MathUtils.sin(yaw) * MathUtils.cos(p));
        ctx.player.setExternalCamera(eye, dir);

        if (controls.consumeInteract()) {
            exitCar();
        }
    }

    private void exitCar() {
        CarState car = ctx.state.car;
        if (Math.abs(ctx.carCtl.speed) > 1.6f) {
            ctx.toast(Lang.pick("Zatrzymaj się, zanim wysiądziesz.", "Stop before you get out."));
            return;
        }
        car.engineOn = false;
        ctx.driving = false;
        ctx.carCtl.reset();
        float c = MathUtils.cos(car.heading);
        float s = MathUtils.sin(car.heading);
        float x = car.x + (-s) * 2.4f;
        float z = car.z + (-c) * 2.4f;
        ctx.player.teleport(x, z, car.heading * MathUtils.radiansToDegrees + 90f);
        lookYaw = 0f;
        lookPitch = 0f;
        ambience.door();
    }

    private void updateSystems(float dt, boolean modal) {
        GameState st = ctx.state;
        float target = Weather.raining(st.day, st.hour()) ? 1f : 0f;
        rain += (target - rain) * Math.min(1f, dt * 0.25f);
        ctx.rain = rain;
        boolean outdoor = ctx.place().outdoor;
        ambience.outdoor = outdoor ? (ctx.driving ? 0.5f : 1f) : 0.12f;
        ambience.rain = rain * (outdoor ? (ctx.driving ? 0.5f : 1f) : 0.25f);
        ambience.master = modal ? 0.5f : 1f;
        if (ctx.driving && st.car.engineOn) {
            ambience.engine = ctx.carCtl.enginePedal();
            ambience.rpm = MathUtils.clamp(ctx.carCtl.rpmNorm(), 0.08f, 1.1f);
        } else {
            ambience.engine = -1f;
        }
        if (!modal && !ctx.driving && ctx.player.consumeStep()) {
            ambience.step();
        }
        questTimer += dt;
        if (questTimer > 2f) {
            questTimer = 0f;
            QuestSystem.tick(ctx);
        }
    }

    private void checkNeeds() {
        GameState s = ctx.state;
        if (s.hunger < 20f && !hungerWarned) {
            ctx.toast(Lang.pick("Jesteś bardzo głodny. Zjedz coś albo poproś mamę o obiad.", "You are very hungry. Eat something or ask mum for dinner."));
            hungerWarned = true;
        } else if (s.hunger > 40f) {
            hungerWarned = false;
        }
        if (s.energy < 15f && !energyWarned) {
            ctx.toast(Lang.pick("Padasz ze zmęczenia. Idź spać.", "You are exhausted. Go to sleep."));
            energyWarned = true;
        } else if (s.energy > 35f) {
            energyWarned = false;
        }
        if (s.health <= 0f) {
            ctx.driving = false;
            ctx.carCtl.reset();
            ctx.advance(3 * 1440);
            long fee = Math.min(s.money, 20000L);
            s.money -= fee;
            s.health = 50f;
            s.hunger = 60f;
            s.energy = 60f;
            ctx.toast(Lang.pick("Zemdlałeś. Trzy dni w szpitalu, rachunek: ", "You collapsed. Three days in hospital, bill: ") + Money.fmt(fee));
        }
    }

    private void updateButtons(boolean modal) {
        Prop held = ctx.interaction.getHeld();
        boolean walking = !modal && !ctx.driving;
        boolean heldSale = held != null && held.forSale;
        basketBtn.setVisible(walking && heldSale && ctx.shopping.hasBasket);
        stowBtn.setVisible(walking && held != null && (!heldSale || !ctx.shopping.hasBasket));
        dropBtn.setVisible(walking && held != null);
        if (held != null) {
            if (held.isBag()) {
                stowBtn.setText(Lang.pick("ROZPAKUJ", "UNPACK"));
            } else if (heldSale && !ctx.shopping.hasBasket) {
                stowBtn.setText(Lang.pick("KRADNIJ", "STEAL"));
            } else {
                stowBtn.setText(Lang.pick("DO PLECAKA", "TO BACKPACK"));
            }
        }
        driveHud.setVisible(!modal && ctx.driving);
        // w aucie nie ma okrągłego przycisku akcji: zasłaniały go gaz i hamulec
        controls.setActionEnabled(!ctx.driving);
        if (ctx.driving) {
            engineBtn.setText(ctx.state.car.engineOn ? Lang.pick("ZGAŚ", "SWITCH OFF") : Lang.pick("ODPAL", "START"));
            gearboxBtn.setText(ctx.carCtl.autoGearbox
                    ? Lang.pick("AUTOMAT: " + (ctx.carCtl.isReverseSelected() ? "R" : "D"), "AUTO: " + (ctx.carCtl.isReverseSelected() ? "R" : "D"))
                    : Lang.pick("SKRZYNIA: RĘCZNA", "GEARBOX: MANUAL"));
            gearUpBtn.setVisible(!ctx.carCtl.autoGearbox);
            gearDownBtn.setVisible(true);
            gearDownBtn.setText(ctx.carCtl.autoGearbox
                    ? (ctx.carCtl.isReverseSelected() ? "D" : "R")
                    : "BIEG -");
        }
    }

    // --- rysowanie ---

    private void draw3d(float dt) {
        GameState s = ctx.state;
        float h = s.minute / 60f;
        float day = (h < 5f || h >= 21f) ? 0f : h < 7f ? (h - 5f) / 2f : h >= 19f ? (21f - h) / 2f : 1f;
        float wet = 1f - 0.4f * rain;
        boolean outdoor = ctx.place().outdoor;
        float dusk = (day > 0f && day < 0.6f) ? 1f - Math.abs(day - 0.3f) / 0.3f : 0f;

        float hr = MathUtils.lerp(0.03f, 0.74f, day) + 0.25f * dusk;
        float hg = MathUtils.lerp(0.04f, 0.82f, day) + 0.10f * dusk;
        float hb = MathUtils.lerp(0.09f, 0.92f, day);
        float gray = MathUtils.lerp(0.05f, 0.62f, day);
        hr = MathUtils.lerp(hr, gray, 0.55f * rain);
        hg = MathUtils.lerp(hg, gray, 0.55f * rain);
        hb = MathUtils.lerp(hb, gray, 0.55f * rain);
        float tr = MathUtils.lerp(0.01f, 0.28f, day) * wet;
        float tg = MathUtils.lerp(0.02f, 0.48f, day) * wet;
        float tb = MathUtils.lerp(0.06f, 0.86f, day) * wet;

        float tSun = MathUtils.clamp((h - 6f) / 13f, 0f, 1f) * MathUtils.PI;
        dir.set(-MathUtils.cos(tSun) * 0.7f, -0.28f - MathUtils.sin(tSun) * 0.72f, -0.35f).nor();
        float sunPow = 0.78f * day * (1f - 0.65f * rain);
        if (outdoor) {
            ambient.color.set((0.12f + 0.40f * day) * wet, (0.12f + 0.40f * day) * wet, (0.16f + 0.38f * day) * wet, 1f);
            lamp.color.set(0f, 0f, 0f, 1f);
            fog.color.set(hr, hg, hb, 1f);
        } else {
            ambient.color.set(0.50f, 0.48f, 0.45f, 1f);
            Vector3 pp = ctx.player.getPosition();
            lamp.position.set(pp.x, 2.4f, pp.z);
            lamp.color.set(1f, 0.9f, 0.7f, 1f);
            fog.color.set(0.02f, 0.02f, 0.03f, 1f);
        }
        if (shadowLight != null) {
            shadowLight.direction.set(dir).nor();
            shadowLight.color.set(outdoor ? sunPow : 0.25f, outdoor ? sunPow * 0.96f : 0.25f, outdoor ? sunPow * 0.86f : 0.25f, 1f);
        } else {
            sun.direction.set(dir).nor();
            sun.color.set(outdoor ? sunPow : 0.25f, outdoor ? sunPow * 0.96f : 0.25f, outdoor ? sunPow * 0.86f : 0.25f, 1f);
        }

        // cienie: osobne przejście z punktu widzenia słońca
        boolean wantShadows = shadowLight != null && ctx.quality != Quality.LOW && outdoor && day > 0.05f;
        if (wantShadows) {
            try {
                tmp.set(ctx.player.getCamera().position);
                shadowLight.begin(tmp, ctx.player.getCamera().direction);
                shadowBatch.begin(shadowLight.getCamera());
                ctx.area.render(shadowBatch, environment, shadowLight.getCamera());
                shadowBatch.end();
                shadowLight.end();
                environment.shadowMap = shadowLight;
            } catch (Throwable t) {
                // Nie wyłączaj cieni po pierwszej nieudanej klatce bez śladu w logu.
                Gdx.app.error("Apex", "Nie udało się wyrenderować mapy cieni; w tej klatce używam światła bez cieni.", t);
                environment.shadowMap = null;
            }
        } else {
            environment.shadowMap = null;
        }

        if (post != null) {
            post.begin();
        }
        Gdx.gl.glClearColor(outdoor ? hr : 0.02f, outdoor ? hg : 0.02f, outdoor ? hb : 0.03f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        if (outdoor) {
            drawSky(day, hr, hg, hb, tr, tg, tb);
        }
        modelBatch.begin(ctx.player.getCamera());
        ctx.area.render(modelBatch, environment, ctx.player.getCamera());
        if (ctx.driving) {
            interior.render(modelBatch, environment);
        }
        modelBatch.end();
        if (post != null) {
            float autumn = ctx.state.autumnTone();
            tint.set(1f + 0.07f * day * autumn, 1f - 0.02f * autumn, 1f - 0.06f * day * autumn + 0.05f * rain, 1f);
            float bloom = ctx.quality == Quality.LOW ? 0f : (day > 0.4f ? 0.5f : 0.85f);
            post.end(tint, bloom, 0.34f, 0.020f, rain, dt, ctx.state.autumnTone());
        }
    }

    private void drawSky(float day, float hr, float hg, float hb, float tr, float tg, float tb) {
        com.badlogic.gdx.graphics.Camera cam = ctx.player.getCamera();
        float w = Gdx.graphics.getWidth();
        float hgt = Gdx.graphics.getHeight();
        tmp.set(cam.direction.x, 0f, cam.direction.z);
        if (tmp.len2() < 1e-4f) {
            tmp.set(0f, 0f, -1f);
        }
        tmp.nor().scl(400f).add(cam.position);
        cam.project(tmp);
        float hy = MathUtils.clamp(tmp.y, 0f, hgt);
        Color horizon = new Color(hr, hg, hb, 1f);
        Color top = new Color(tr, tg, tb, 1f);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.rect(0f, 0f, w, hy, horizon, horizon, horizon, horizon);
        shapes.rect(0f, hy, w, hgt - hy, horizon, horizon, top, top);
        if (day < 0.3f) {
            shapes.setColor(1f, 1f, 1f, 1f);
            for (Vector3 st : stars) {
                if (cam.direction.dot(st) > 0.2f) {
                    tmp.set(st).scl(300f).add(cam.position);
                    cam.project(tmp);
                    if (tmp.y > hy) {
                        shapes.rect(tmp.x, tmp.y, 2f, 2f);
                    }
                }
            }
        }
        tmp.set(dir).scl(-1f).nor();
        if (day > 0.05f && cam.direction.dot(tmp) > 0.15f) {
            tmp.scl(300f).add(cam.position);
            cam.project(tmp);
            shapes.setColor(1f, 0.95f, 0.72f, 1f);
            shapes.circle(tmp.x, tmp.y, hgt * 0.045f, 24);
        }
        tmp.set(0.35f, 0.55f, -0.75f).nor();
        if (day < 0.25f && cam.direction.dot(tmp) > 0.15f) {
            tmp.scl(300f).add(cam.position);
            cam.project(tmp);
            shapes.setColor(0.9f, 0.92f, 1f, 1f);
            shapes.circle(tmp.x, tmp.y, hgt * 0.03f, 20);
        }
        shapes.end();
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
    }

    private String actionLabel() {
        InteractionSystem in = ctx.interaction;
        if (ctx.driving) {
            // wysiadanie ma własny przycisk w panelu jazdy
            return "";
        }
        if (in.hasActionTarget()) {
            return Lang.pick("AKCJA", "USE");
        }
        if (in.getHeld() != null) {
            return Lang.pick("ODŁÓŻ", "DROP");
        }
        if (in.getTargetProp() != null) {
            return Lang.pick("WEŹ", "TAKE");
        }
        return "";
    }

    private void drawHud(float dt, boolean modal) {
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        GameState s = ctx.state;
        String prompt = modal || ctx.driving ? null : ctx.interaction.prompt();
        String label = modal ? "" : actionLabel();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if (!ctx.driving && !modal) {
            shapes.setColor(1f, 1f, 1f, prompt != null ? 0.95f : 0.6f);
            shapes.circle(w / 2f, h / 2f, prompt != null ? 5f : 3f, 16);
        }
        if (!modal) {
            controls.render(shapes, !label.isEmpty());
        }
        if (ctx.driving && !modal) {
            DashboardHud.drawShapes(shapes, ctx.carCtl, s.car, w, h);
        }
        if (!modal) {
            // Większy, szerszy kadr pokazuje układ kilku kwartałów, a nie tylko najbliższy skrzyżowanie.
            float ms = ui.u * 2.0f;
            Minimap.draw(shapes, ctx, 10f, h - 14f - font.getLineHeight() * 2f - ms, ms,
                    ctx.driving ? 360f : 260f);
        }
        if (rain > 0.05f && ctx.place().outdoor && !modal) {
            shapes.setColor(0.78f, 0.84f, 0.95f, 0.32f * rain);
            int n = (int) (dropX.length * rain);
            for (int i = 0; i < n; i++) {
                dropY[i] -= dt * 950f;
                if (dropY[i] < -30f) {
                    dropY[i] = h + MathUtils.random(h * 0.3f);
                    dropX[i] = MathUtils.random(w);
                }
                shapes.rect(dropX[i], dropY[i], 1.5f, 16f + (i % 5) * 4f);
            }
        }
        if (ctx.fade > 0f) {
            shapes.setColor(0f, 0f, 0f, Math.min(1f, ctx.fade));
            shapes.rect(0f, 0f, w, h);
            ctx.fade -= dt * 0.8f;
        }
        shapes.end();

        batch.begin();
        if (!modal) {
            float ms = ui.u * 2.0f;
            Minimap.drawText(batch, ui, ctx, 10f, h - 14f - font.getLineHeight() * 2f - ms, ms);
        }
        String status = s.dateText() + " " + s.clockText() + "   " + Money.fmt(s.money) + "   " + Gdx.graphics.getFramesPerSecond() + " FPS";
        font.draw(batch, status, 10f, h - 10f);
        font.draw(batch, Lang.pick("Głód ", "Hunger ") + Math.round(s.hunger) + Lang.pick("  Energia ", "  Energy ") + Math.round(s.energy)
                + Lang.pick("  Zdrowie ", "  Health ") + Math.round(s.health) + "   [" + ctx.place().label() + "]", 10f, h - 10f - font.getLineHeight());
        if (ctx.driving && !modal) {
            DashboardHud.drawText(batch, ui, ctx.carCtl, s.car, w, h);
        } else if (prompt != null) {
            font.draw(batch, prompt, 0f, h * 0.35f, w, Align.center, false);
        }
        Prop held = ctx.interaction.getHeld();
        if (held != null && !modal && !ctx.driving) {
            font.draw(batch, Lang.pick("Trzymasz: ", "Holding: ") + held.label() + String.format(" (%.1f kg)", held.weightKg()),
                    0f, h * 0.28f, w, Align.center, false);
        }
        if (ctx.shopping.hasBasket && !modal) {
            font.draw(batch, Lang.pick("Koszyk: ", "Basket: ") + ctx.shopping.basket.size() + " — " + Money.fmt(ctx.shopping.total()),
                    10f, h * 0.2f);
        }
        float ty = h * 0.72f;
        Iterator<Toast> it = ctx.toasts.iterator();
        while (it.hasNext()) {
            Toast t = it.next();
            t.ttl -= dt;
            if (t.ttl <= 0f) {
                it.remove();
                continue;
            }
            font.draw(batch, t.text, 10f, ty, w * 0.6f, Align.left, true);
            layout.setText(font, t.text, font.getColor(), w * 0.6f, Align.left, true);
            ty -= layout.height + font.getLineHeight() * 0.3f;
        }
        if (!label.isEmpty() && !modal) {
            layout.setText(font, label);
            font.draw(batch, label, controls.buttonX() - layout.width / 2f, controls.buttonY() + layout.height / 2f);
        }
        batch.end();
    }

    @Override
    public void resize(int width, int height) {
        ctx.player.resize(width, height);
        ui.resize(width, height);
        screenProjection.setToOrtho2D(0f, 0f, width, height);
        batch.setProjectionMatrix(screenProjection);
        shapes.setProjectionMatrix(screenProjection);
        if (post == null) {
            post = new PostFx(width, height);
            if (!post.ready()) {
                post.dispose();
                post = null;
            }
        } else {
            post.resize(width, height);
        }
    }

    @Override
    public void pause() {
        SaveManager.save(ctx.state, ctx.focusX(), ctx.focusZ());
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
    }

    @Override
    public void dispose() {
        SaveManager.save(ctx.state, ctx.focusX(), ctx.focusZ());
        modelBatch.dispose();
        if (shadowBatch != null) {
            shadowBatch.dispose();
        }
        if (shadowLight != null) {
            shadowLight.dispose();
        }
        if (post != null) {
            post.dispose();
        }
        interior.dispose();
        ctx.area.dispose();
        Models.dispose();
        Textures.dispose();
        ModelLibrary.dispose();
        batch.dispose();
        shapes.dispose();
        ui.dispose();
        ambience.dispose();
        ctx.audio.dispose();
    }
}
