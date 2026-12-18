package com.silverignis.sessions;

import com.silverignis.components.Caster;
import com.silverignis.components.ManaStats;
import com.silverignis.components.Stats;
import com.silverignis.components.Team;
import com.silverignis.registry.Monster;
import com.silverignis.skills.SkillLibrary;

import java.util.List;

public class PlayerProfile {

    private final Monster species = Monster.BEASTKIN;
    private final Caster caster;
    private final Stats stats;
    private int progressionLevel;

    /** Capacity and regen only — the per-battle bar lives on the Encounter. */
    private final ManaStats manaStats = new ManaStats(10, 1f);

    public PlayerProfile(SkillLibrary library){
        this.stats = new Stats(20, 10, 100, 10, 20);
        this.caster = new Caster(Team.PLAYER);

        caster.setBasicAttack(library.get("wind_slash"));
        // TEMP session 6 testing: void_collapse + miasma_beam + seed_bomb in the starting deck
        for (String id : List.of("wind_strike", "fire_blast", "heal", "ice_beam", "shield", "electro_ball", "void_collapse", "miasma_beam", "seed_bomb", "flame_torrent", "overgrowth")) {
            caster.getDeck().add(library.get(id));
        }

        this.progressionLevel = 0;
    }

    public Monster getSpecies() { return species; }
    public Caster getCaster() { return caster; }
    public Stats getStats() { return stats; }

    public void progressPlayer() { this.progressionLevel++; }
    public int getProgressionLevel() {
        return progressionLevel;
    }
    public ManaStats getManaStats(){ return manaStats; }
}
