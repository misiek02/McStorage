package pl.misiek.copperpipes.card;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;

/**
 * A ready-made set of card rules, loaded from {@code data/<namespace>/card_presets/*.json}:
 * <pre>
 * { "name": {"translate": "preset.copperpipes.gold"}, "icon": "minecraft:gold_ingot",
 *   "rules": ["#c:ingots/gold", "#c:nuggets/gold"] }
 * </pre>
 * {@code name} is a text component, so a plain string works too.
 */
public record CardPreset(Component name, Holder<Item> icon, List<String> rules) {
	public static final Codec<CardPreset> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ComponentSerialization.CODEC.fieldOf("name").forGetter(CardPreset::name),
			Item.CODEC.fieldOf("icon").forGetter(CardPreset::icon),
			Codec.STRING.listOf(1, SortingCard.MAX_RULES).fieldOf("rules").forGetter(CardPreset::rules)
	).apply(instance, CardPreset::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, CardPreset> STREAM_CODEC = StreamCodec.composite(
			ComponentSerialization.STREAM_CODEC, CardPreset::name,
			Item.STREAM_CODEC, CardPreset::icon,
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(SortingCard.MAX_RULES)), CardPreset::rules,
			CardPreset::new);
}
