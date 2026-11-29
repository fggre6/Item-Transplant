package com.example.itemtransplant.behavior;

/**
 * Pure-Java data model describing the high-version local behavior of an
 * injected item (M4 scope). No Minecraft/mixin dependencies here on purpose:
 * this class is fully independent and cannot be broken by a Mixin target
 * mismatch in CI, so it can be completed safely before compilation verifies.
 *
 * Why: modified project_constraints #3/#6 - reproduce high-version interaction
 * prediction on the low-version client to keep C2S semantics aligned.
 */
public final class BehaviorProfile {
    /** Use cooldown in ticks (mirrors Item.getUseDuration). */
    public final int useDuration;
    /** Melee attack damage applied locally. */
    public final float attackDamage;
    /** Mining/destroy speed multiplier. */
    public final float destroySpeed;
    /** Whether using this item triggers an eat/drink animation. */
    public final boolean eating;
    /** Whether using this item triggers a swing (attack) animation. */
    public final boolean swinging;
    /** Whether the item has a charge/reload state machine (e.g. crossbow). */
    public final boolean chargeable;

    private BehaviorProfile(int useDuration, float attackDamage, float destroySpeed,
                            boolean eating, boolean swinging, boolean chargeable) {
        this.useDuration = useDuration;
        this.attackDamage = attackDamage;
        this.destroySpeed = destroySpeed;
        this.eating = eating;
        this.swinging = swinging;
        this.chargeable = chargeable;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Conservative default: no special local behavior (safest for anti-cheat). */
    public static BehaviorProfile neutral() {
        return builder().build();
    }

    public static final class Builder {
        private int useDuration;
        private float attackDamage = 1.0F;
        private float destroySpeed = 1.0F;
        private boolean eating;
        private boolean swinging;
        private boolean chargeable;

        public Builder useDuration(int v) { this.useDuration = v; return this; }
        public Builder attackDamage(float v) { this.attackDamage = v; return this; }
        public Builder destroySpeed(float v) { this.destroySpeed = v; return this; }
        public Builder eating(boolean v) { this.eating = v; return this; }
        public Builder swinging(boolean v) { this.swinging = v; return this; }
        public Builder chargeable(boolean v) { this.chargeable = v; return this; }

        public BehaviorProfile build() {
            return new BehaviorProfile(useDuration, attackDamage, destroySpeed, eating, swinging, chargeable);
        }
    }
}
