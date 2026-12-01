package dogville.common;

public enum MsgType {

    JOIN(Dir.C2S),
    JOIN_OK(Dir.S2C),
    JOIN_ERR(Dir.S2C),
    LOBBY(Dir.S2C),
    READY(Dir.C2S),
    START(Dir.S2C),
    GOAL(Dir.S2C),

    CHAPTER(Dir.S2C),
    ROUND(Dir.S2C),
    ACTION(Dir.C2S),
    ACTION_ACK(Dir.S2C),
    RESULT(Dir.S2C),
    STATE(Dir.S2C),
    SCORE(Dir.S2C),
    MOVE(Dir.C2S),
    POS(Dir.S2C),

    VOTE_OPEN(Dir.S2C),
    VOTE(Dir.C2S),
    VOTE_RESULT(Dir.S2C),

    CHAT(Dir.BOTH),
    END(Dir.S2C),
    PING(Dir.C2S),
    PONG(Dir.S2C),
    ERR(Dir.S2C),
    LEAVE(Dir.BOTH);

    public enum Dir {
        C2S, S2C, BOTH
    }

    private final Dir dir;

    MsgType(Dir dir) {
        this.dir = dir;
    }

    public boolean allowedFromClient() {
        return dir != Dir.S2C;
    }
}