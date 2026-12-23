package com.silverignis.skills.visuals;

import com.silverignis.skills.visuals.projectile.*;
import com.silverignis.skills.visuals.lob.*;
import com.silverignis.skills.visuals.beam.*;
import com.silverignis.skills.visuals.strike.*;
import com.silverignis.skills.visuals.zone.*;
import com.silverignis.skills.visuals.aura.*;
import com.silverignis.assets.GameAssets;

import com.silverignis.render.RenderContext;

import java.util.Map;
import java.util.function.Supplier;

public final class SkillVisuals {

    private SkillVisuals() {}

    public static GameAssets assets;
    private static FlameClawVisual.Resources claw;
    private static WindStrikeVisual.Resources wind;

    public static void init(GameAssets gameAssets, RenderContext rc) {
        var shaders = rc.skillShaders;
        assets = gameAssets;
        claw = FlameClawVisual.Resources.load(gameAssets, rc::placeRibbon, shaders.ribbon("flame_claw", "flame_claw"));
        wind = WindStrikeVisual.Resources.load(gameAssets, rc::placeRibbon, shaders.ribbon("wind_strike", "wind_strike"));
    }

    private static final Map<String, Supplier<SkillVisual>> CATALOG = Map.ofEntries(
      // per-skill visuals land here as each shape migrates
        //projectile skills
        Map.entry("dark_blast", DarkBlastVisual::new),
        Map.entry("fire_blast", FireBlastVisual::new),
        Map.entry("wind_slash", WindSlashVisual::new),
        Map.entry("toxic_spine", ToxicSpineVisual::new),
        Map.entry("arc_bolt", ArcBoltVisual::new),
        Map.entry("umbral_wave", UmbralWaveVisual::new),
        Map.entry("volt_lance", VoltLanceVisual::new),
        Map.entry("void_collapse", VoidCollapseVisual::new),
        //lob skills
        Map.entry("venom_bomb", VenomBombVisual::new),
        Map.entry("electro_ball", ElectroBallVisual::new),
        Map.entry("seed_bomb", SeedBombVisual::new),
        //beam skills
        Map.entry("ice_beam", IceBeamVisual::new),
        Map.entry("thunder", ThunderVisual::new),
        Map.entry("flame_torrent", FlameTorrentVisual::new),
        Map.entry("miasma_beam", MiasmaBeamVisual::new),
        //strike skills
        Map.entry("wind_strike", () -> new WindStrikeVisual(wind)),
        Map.entry("flame_claw", () -> new FlameClawVisual(claw)),
        Map.entry("verdant_fang", VerdantFangVisual::new),
        //zone skills
        Map.entry("frost_trap", FrostTrapVisual::new),
        Map.entry("void_pull", VoidPullVisual::new),
        //lob clouds — synthetic zones named <parent>_cloud
        Map.entry("venom_bomb_cloud", VenomBombCloudVisual::new),
        Map.entry("electro_ball_cloud", ElectroBallCloudVisual::new),
        // ponytail: green venom cloud stands in for the seed bomb's landing puff
        Map.entry("seed_bomb_cloud", VenomBombCloudVisual::new),
        //aura skills
        Map.entry("shield", ShieldVisual::new),
        Map.entry("heal", HealVisual::new),
        Map.entry("regen", RegenVisual::new),
        Map.entry("spore_draught", SporeDraughtVisual::new),
        Map.entry("overgrowth", OvergrowthVisual::new),
        Map.entry("power_up", PowerUpVisual::new),
        Map.entry("magic_up", MagicUpVisual::new)
    );

    public static boolean has(String name) {return CATALOG.containsKey(name);}

    public static SkillVisual create(String name) {
        Supplier<SkillVisual> s = CATALOG.get(name);
        if ( s == null ) throw new IllegalArgumentException(
            "Unknown skill visual '" + name + "' (known: " + CATALOG.keySet() + ")");
        return s.get();
    }
}
