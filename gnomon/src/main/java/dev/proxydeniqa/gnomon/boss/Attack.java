package dev.proxydeniqa.gnomon.boss;

/** One move: the animation it plays, how long it lasts, when it may be used and what happens on every tick of it. */
public record Attack(String anim, int length, double minRange, double maxRange, int phase, Script script) {
    @FunctionalInterface
    public interface Script {
        void tick(BossEntity boss, int t);
    }
}
