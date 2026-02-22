package org.CinturonCris.plugin.oneblock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One phase in oneblock progression: objective (blocks to mine to advance) and block IDs.
 */
public final class OneblockPhaseConfig {

    private final int objective;
    private final List<String> blocks;

    public OneblockPhaseConfig(int objective, List<String> blocks) {
        this.objective = Math.max(1, objective);
        this.blocks = blocks == null || blocks.isEmpty()
                ? new ArrayList<>()
                : new ArrayList<>(blocks);
    }

    public int getObjective() {
        return objective;
    }

    public List<String> getBlocks() {
        return Collections.unmodifiableList(blocks);
    }

    public boolean hasBlocks() {
        return !blocks.isEmpty();
    }
}
