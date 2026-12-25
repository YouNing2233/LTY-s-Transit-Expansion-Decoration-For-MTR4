
package dev.js.mtrheadlight.xiamen.drinks;

import java.util.List;

import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.text.Text;
import net.minecraft.util.math.random.Random;

public final class DrinksMachinePotions {

    private DrinksMachinePotions() {
    }

    public enum Preset {

        MIXED("mixed", "message.mtrlte.drinks_machine.preset.mixed",
                Potions.LONG_SWIFTNESS,
                Potions.LONG_REGENERATION,
                Potions.LONG_FIRE_RESISTANCE,
                Potions.LONG_LEAPING,
                Potions.LONG_NIGHT_VISION,
                Potions.LONG_WATER_BREATHING,
                Potions.HEALING),

        NIGHTLY("nightly", "message.mtrlte.drinks_machine.preset.nightly",
                Potions.LONG_NIGHT_VISION,
                Potions.LONG_WATER_BREATHING,
                Potions.LONG_SWIFTNESS,
                Potions.LONG_LEAPING,
                Potions.LONG_SLOW_FALLING),

        STRENGTH("strength", "message.mtrlte.drinks_machine.preset.strength",
                Potions.STRONG_STRENGTH,
                Potions.LONG_SWIFTNESS,
                Potions.LONG_FIRE_RESISTANCE,
                Potions.LONG_REGENERATION,
                Potions.HEALING),

        VITALITY("vitality", "message.mtrlte.drinks_machine.preset.vitality",
                Potions.STRONG_HEALING,
                Potions.LONG_REGENERATION,
                Potions.LONG_FIRE_RESISTANCE,
                Potions.LONG_LEAPING,
                Potions.HEALING);

        private final String id;
        private final String translationKey;
        private final List<Potion> potions;

        Preset(final String id, final String translationKey, final Potion... potions) {
            this.id = id;
            this.translationKey = translationKey;
            this.potions = List.of(potions);
        }

        public String id() {
            return this.id;
        }

        public Text displayName() {
            return Text.translatable(this.translationKey);
        }

        public List<Potion> potions() {
            return this.potions;
        }

        public Preset next() {
            final Preset[] all = values();
            return all[(this.ordinal() + 1) % all.length];
        }

        public Potion pick(final Random random) {
            return this.potions.get(random.nextInt(this.potions.size()));
        }

        public static Preset byId(final String id) {
            for (final Preset preset : values()) {
                if (preset.id.equals(id)) {
                    return preset;
                }
            }
            return MIXED;
        }
    }
}
