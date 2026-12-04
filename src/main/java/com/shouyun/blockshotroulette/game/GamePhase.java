package com.shouyun.blockshotroulette.game;

/**
 * Authoritative server-side state machine phases for a 2-player Blockshot Roulette match.
 */
public enum GamePhase {
    WAITING,
    INTRO_CUTSCENE,
    WAIVER_SIGNING,
    ROUND_INIT,
    SHOW_SHELLS,
    DEAL_ITEMS,
    TURN_IDLE,
    HOLDING_GUN,
    ANIMATING_ITEM,
    ANIMATING_SHOT,
    ANIMATING_PUMP,
    ROUND_END,
    MATCH_OVER;

    public static GamePhase byOrdinal(int ordinal) {
        GamePhase[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return WAITING;
        }
        return values[ordinal];
    }
}
