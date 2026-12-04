package com.shouyun.blockshotroulette.game;

import java.util.Random;

/**
 * Decision engine for Seat 1 Dealer / Boss AI.
 * Tracks known live/blank probabilities, respects spyglass/inverter memory, and uses all 8 items strategically.
 */
public final class RouletteAI {
    public record Decision(Action action, int slotIndex) {
        public enum Action {
            USE_ITEM,
            SHOOT_OPPONENT,
            SHOOT_SELF
        }
    }

    private RouletteAI() {}

    /**
     * @param knownCurrentShell 0 = unknown, 1 = known LIVE, 2 = known BLANK
     */
    public static Decision decide(
            BossProfile profile,
            RouletteItemType[] aiSlots,
            RouletteItemType[] playerSlots,
            int aiHp,
            int maxHp,
            int remainingLive,
            int remainingBlank,
            boolean alreadySawedOff,
            boolean opponentHandcuffed,
            boolean aiHasTotem,
            int knownCurrentShell,
            Random random
    ) {
        int total = Math.max(1, remainingLive + remainingBlank);
        float liveProb = (float) remainingLive / total;

        // Warden perk: keen hearing gives a chance to deduce the current shell
        if (knownCurrentShell == 0 && profile == BossProfile.WARDEN && random.nextFloat() < profile.getPerkChance()) {
            // Handled via caller when peeking; here we bias slightly toward optimal play
        }

        // 1. Heal if wounded
        if (aiHp < maxHp) {
            int appleSlot = findSlot(aiSlots, RouletteItemType.GOLDEN_APPLE);
            if (appleSlot >= 0) {
                return new Decision(Decision.Action.USE_ITEM, appleSlot);
            }
        }

        // 2. Activate Mini Totem if low HP and don't already have protection
        if (!aiHasTotem && aiHp <= 2) {
            int totemSlot = findSlot(aiSlots, RouletteItemType.MINI_TOTEM);
            if (totemSlot >= 0) {
                return new Decision(Decision.Action.USE_ITEM, totemSlot);
            }
        }

        // 3. Handcuff opponent if not already cuffed and multiple shells remain
        if (!opponentHandcuffed && total >= 2) {
            int chainsSlot = findSlot(aiSlots, RouletteItemType.CHAINS);
            if (chainsSlot >= 0) {
                return new Decision(Decision.Action.USE_ITEM, chainsSlot);
            }
        }

        // 4. Use Spyglass when uncertain and chamber is mixed
        if (knownCurrentShell == 0 && remainingLive > 0 && remainingBlank > 0) {
            int spyglassSlot = findSlot(aiSlots, RouletteItemType.SPYGLASS);
            if (spyglassSlot >= 0) {
                return new Decision(Decision.Action.USE_ITEM, spyglassSlot);
            }
        }

        // 5. If known BLANK: invert into LIVE or eject via Milk Bucket if helpful
        if (knownCurrentShell == 2) {
            int inverterSlot = findSlot(aiSlots, RouletteItemType.INVERTER);
            if (inverterSlot >= 0) {
                return new Decision(Decision.Action.USE_ITEM, inverterSlot);
            }
            // Otherwise shoot self for an extra turn!
            return new Decision(Decision.Action.SHOOT_SELF, -1);
        }

        // 6. If known LIVE (or high live probability): saw off shotgun for double damage
        if (!alreadySawedOff && (knownCurrentShell == 1 || (remainingBlank == 0 && remainingLive > 0) || liveProb >= 0.72f)) {
            int sawSlot = findSlot(aiSlots, RouletteItemType.HANDSAW);
            if (sawSlot >= 0) {
                return new Decision(Decision.Action.USE_ITEM, sawSlot);
            }
        }

        // 7. Steal a useful item with Ender Pearl if opponent holds one
        int pearlSlot = findSlot(aiSlots, RouletteItemType.ENDER_PEARL);
        if (pearlSlot >= 0 && hasStealableItem(playerSlots)) {
            return new Decision(Decision.Action.USE_ITEM, pearlSlot);
        }

        // 8. Milk bucket to cycle chamber when uncertain and chamber is balanced/unfavorable
        if (knownCurrentShell == 0 && total >= 2 && liveProb < 0.5f && liveProb > 0.0f) {
            int milkSlot = findSlot(aiSlots, RouletteItemType.MILK_BUCKET);
            if (milkSlot >= 0 && random.nextFloat() < 0.55f) {
                return new Decision(Decision.Action.USE_ITEM, milkSlot);
            }
        }

        // 9. Fire decision
        if (knownCurrentShell == 1 || remainingBlank == 0) {
            return new Decision(Decision.Action.SHOOT_OPPONENT, -1);
        }
        if (remainingLive == 0) {
            return new Decision(Decision.Action.SHOOT_SELF, -1);
        }
        if (liveProb >= 0.5f) {
            return new Decision(Decision.Action.SHOOT_OPPONENT, -1);
        }
        return new Decision(Decision.Action.SHOOT_SELF, -1);
    }

    private static int findSlot(RouletteItemType[] slots, RouletteItemType target) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == target) {
                return i;
            }
        }
        return -1;
    }

    private static boolean hasStealableItem(RouletteItemType[] slots) {
        for (RouletteItemType item : slots) {
            if (item != null && item != RouletteItemType.ENDER_PEARL) {
                return true;
            }
        }
        return false;
    }
}
