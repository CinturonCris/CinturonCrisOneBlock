package org.CinturonCris.plugin.oneblock;

import org.CinturonCris.plugin.util.MessageConfig;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;

/**
 * HUD that shows Oneblock progress: phase and blocks mined toward objective.
 * Adapted from healthbar TargetHpHud; displays progress bar text instead of health.
 */
public final class OneblockProgressHud extends CustomUIHud {

    private volatile boolean visible;
    private volatile Message progressText = Message.empty();
    private volatile float progressPercent = 0f;

    public OneblockProgressHud(@Nonnull PlayerRef playerRef) {
        super(playerRef);
    }

    public void setProgress(int phaseIndex, int minedInPhase, int phaseObjective, int totalMined) {
        this.visible = true;
        String text = MessageConfig.getInstance().getMessage("progress_phase_format",
                phaseIndex + 1, minedInPhase, phaseObjective, totalMined);
        this.progressText = Message.raw(text);
        this.progressPercent = phaseObjective <= 0 ? 1f : Math.max(0f, Math.min(1f, (float) minedInPhase / phaseObjective));
    }

    public void setProgressFromInfo(OneblockManager.ProgressInfo info) {
        setProgress(info.phaseIndex, info.minedInPhase, info.phaseObjective, info.totalMined);
    }

    public void hideProgress() {
        this.visible = false;
        this.progressText = Message.empty();
        this.progressPercent = 0f;
    }

    @Override
    protected void build(UICommandBuilder builder) {
        builder.append("CinturonCrisOneblock/Hud/OneblockProgress.ui");
        builder.set("#OneblockProgressHud.Visible", this.visible);
        if (this.visible) {
            builder.set("#OneblockProgressHud #ProgressLabel.TextSpans", this.progressText);
        }
    }
}
