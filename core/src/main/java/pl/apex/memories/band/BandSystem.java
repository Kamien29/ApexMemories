package pl.apex.memories.band;

import java.util.ArrayList;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.npc.NpcDef;
import pl.apex.memories.npc.NpcRegistry;
import pl.apex.memories.npc.NpcState;

/** Raz na dobę: motywacja, więzi i kłótnie w zespole, odejścia, zapomniane utwory, niedotrzymane koncerty. */
public final class BandSystem {
    private BandSystem() {
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static void dailyTick(GameContext ctx) {
        GameState s = ctx.state;
        Band b = s.band;

        for (Booking g : b.gigs) {
            if (!g.done && !g.missed && g.day < s.day) {
                g.missed = true;
                s.fame = Math.max(0, s.fame - 8);
                s.npc("janusz").relation -= 15f;
                ctx.toast(Lang.pick("Nie zagrałeś zarezerwowanego koncertu. Janusz jest wściekły.", "You missed a booked gig. Janusz is furious."));
            }
        }
        if (b.members.isEmpty()) {
            return;
        }

        int since = s.day - b.lastRehearsalDay;
        for (Song song : b.songs) {
            if (since > 7) {
                song.proficiency = Math.max(0f, song.proficiency - 0.6f);
            }
        }

        ArrayList<String> ids = new ArrayList<String>(b.members);
        float bondSum = 0f;
        int bondN = 0;
        for (String id : ids) {
            NpcState st = s.npc(id);
            NpcDef d = NpcRegistry.get(id);
            st.motivation = clamp(st.motivation + (since <= 3 ? 1.5f : -4f) + (st.relation > 30f ? 1f : 0f) + (st.relation < 0f ? -2f : 0f), 0f, 100f);
            for (String other : ids) {
                if (other.equals(id)) {
                    continue;
                }
                NpcDef od = NpcRegistry.get(other);
                int oi = NpcRegistry.indexOf(other);
                boolean shared = false;
                for (Genre gn : d.taste) {
                    if (od.taste.contains(gn)) {
                        shared = true;
                    }
                }
                float change = (shared ? 0.5f : -0.3f) - d.temperament * 0.4f + d.sociability * 0.3f;
                st.bonds[oi] = clamp(st.bonds[oi] + change, -100f, 100f);
                bondSum += st.bonds[oi];
                bondN++;
            }
            // kłótnia
            if (ids.size() > 1 && ctx.rng.nextFloat() < d.temperament * 0.05f + (st.motivation < 30f ? 0.04f : 0f)) {
                String other = ids.get(ctx.rng.nextInt(ids.size()));
                if (!other.equals(id)) {
                    NpcDef od = NpcRegistry.get(other);
                    st.bonds[NpcRegistry.indexOf(other)] -= 12f;
                    s.npc(other).bonds[NpcRegistry.indexOf(id)] -= 12f;
                    st.motivation -= 8f;
                    st.relation -= 3f;
                    ctx.toast(d.name + Lang.pick(" pokłócił się z ", " argued with ") + od.name + Lang.pick(" o aranżację.", " over the arrangement."));
                }
            }
        }
        b.chemistry = clamp(b.chemistry + (bondN > 0 && bondSum / bondN > 0f ? 0.3f : -0.6f) + (since <= 3 ? 0.4f : -0.5f), 0f, 100f);

        // odejścia
        for (String id : ids) {
            NpcState st = s.npc(id);
            NpcDef d = NpcRegistry.get(id);
            if (st.motivation < 12f || st.relation < -25f) {
                st.inBand = false;
                b.members.remove(id);
                st.relation -= 10f;
                if (d.ego > 0.65f && st.skill > 40f && ctx.rng.nextFloat() < 0.35f) {
                    st.ownBand = true;
                    ctx.toast(d.name + Lang.pick(" odchodzi i zakłada własny zespół!", " leaves and starts their own band!"));
                } else {
                    ctx.toast(d.name + Lang.pick(" odchodzi z zespołu: brak motywacji.", " leaves the band: no motivation."));
                }
            }
        }
    }
}
