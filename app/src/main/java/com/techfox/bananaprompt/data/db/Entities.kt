package com.techfox.bananaprompt.data.db

import androidx.compose.runtime.Immutable
import com.techfox.bananaprompt.data.Ingredient
import com.techfox.bananaprompt.data.Outfit
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptModel
import io.objectbox.annotation.Entity
import io.objectbox.annotation.Id
import io.objectbox.annotation.Index
import io.objectbox.annotation.Unique
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal fun encodeIdList(ids: List<String>): String {
    val cleaned = ids.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    return JsonArray(cleaned.map { JsonPrimitive(it) }).toString()
}

internal fun decodeIdList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val element = Json.parseToJsonElement(raw)
        val array = element as? JsonArray ?: return@runCatching emptyList()
        array.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }.getOrDefault(emptyList())
}

@Immutable
@Entity
data class PromptEntity(
    @Id(assignable = true) var id: Long = 0,
    @Unique var uuid: String = "",
    var title: String = "",
    /** Stores [PromptModel.id] (e.g., "gemini", "chatgpt"; legacy uppercase values are also supported) */
    var model: String = PromptModel.DEFAULT.id,
    var promptText: String = "",
    var previewImage: String = "",
    var ingredientImage: String = "",
    // Nullable so existing ObjectBox rows created before these columns existed read safely as null.
    var ingredientIdsJson: String? = null,
    var outfitIdsJson: String? = null,
    @Index var createdDate: String = "",
    var copyCount: Int = 0,
    var openCount: Int = 0,
    var backgroundAlignmentY: Float? = null,
    @Index var isPinned: Boolean = false,
    @Index var createdAtMillis: Long = 0
) {
    constructor(
        uuid: String,
        title: String,
        model: String = PromptModel.DEFAULT.id,
        promptText: String,
        previewImage: String = "",
        ingredientImage: String = "",
        createdDate: String = "",
        copyCount: Int = 0,
        openCount: Int = 0,
        backgroundAlignmentY: Float? = null,
        isPinned: Boolean = false,
        createdAtMillis: Long = 0,
        ingredientIdsJson: String? = null,
        outfitIdsJson: String? = null
    ) : this(
        id = 0,
        uuid = uuid,
        title = title,
        model = model,
        promptText = promptText,
        previewImage = previewImage,
        ingredientImage = ingredientImage,
        ingredientIdsJson = ingredientIdsJson,
        outfitIdsJson = outfitIdsJson,
        createdDate = createdDate,
        copyCount = copyCount,
        openCount = openCount,
        backgroundAlignmentY = backgroundAlignmentY,
        isPinned = isPinned,
        createdAtMillis = createdAtMillis
    )
}

@Immutable
@Entity
data class IngredientEntity(
    @Id(assignable = true) var id: Long = 0,
    @Unique var uuid: String = "",
    var name: String = "",
    /** File name inside internal storage */
    var imagePath: String = "",
    var isEncrypted: Boolean = false,
    @Index var createdAtMillis: Long = 0
) {
    constructor(
        uuid: String,
        name: String,
        imagePath: String,
        isEncrypted: Boolean = false,
        createdAtMillis: Long = System.currentTimeMillis()
    ) : this(
        id = 0,
        uuid = uuid,
        name = name,
        imagePath = imagePath,
        isEncrypted = isEncrypted,
        createdAtMillis = createdAtMillis
    )
}

@Immutable
@Entity
data class OutfitEntity(
    @Id(assignable = true) var id: Long = 0,
    @Unique var uuid: String = "",
    var name: String = "",
    /** File name inside internal storage (`filesDir/outfits`) */
    var imagePath: String = "",
    var isEncrypted: Boolean = false,
    @Index var createdAtMillis: Long = 0
) {
    constructor(
        uuid: String,
        name: String,
        imagePath: String,
        isEncrypted: Boolean = false,
        createdAtMillis: Long = System.currentTimeMillis()
    ) : this(
        id = 0,
        uuid = uuid,
        name = name,
        imagePath = imagePath,
        isEncrypted = isEncrypted,
        createdAtMillis = createdAtMillis
    )
}

fun PromptEntity.toPrompt(): Prompt = Prompt(
    id = this.uuid,
    title = this.title,
    model = PromptModel.fromId(this.model),
    promptText = this.promptText,
    previewImage = this.previewImage,
    ingredientImage = this.ingredientImage,
    ingredientIds = decodeIdList(this.ingredientIdsJson),
    outfitIds = decodeIdList(this.outfitIdsJson),
    createdDate = this.createdDate,
    copyCount = this.copyCount,
    openCount = this.openCount,
    backgroundAlignmentY = this.backgroundAlignmentY
)

fun Prompt.toEntity(
    id: Long = 0,
    isPinned: Boolean = false,
    createdAtMillis: Long = 0
): PromptEntity = PromptEntity(
    id = id,
    uuid = this.id,
    title = this.title,
    model = this.model.id,
    promptText = this.promptText,
    previewImage = this.previewImage,
    ingredientImage = this.ingredientImage,
    ingredientIdsJson = encodeIdList(this.ingredientIds),
    outfitIdsJson = encodeIdList(this.outfitIds),
    createdDate = this.createdDate,
    copyCount = this.copyCount,
    openCount = this.openCount,
    backgroundAlignmentY = this.backgroundAlignmentY,
    isPinned = isPinned,
    createdAtMillis = createdAtMillis
)

fun IngredientEntity.toIngredient(): Ingredient = Ingredient(
    id = this.uuid,
    name = this.name,
    imagePath = this.imagePath,
    isEncrypted = this.isEncrypted
)

fun Ingredient.toEntity(
    id: Long = 0,
    createdAtMillis: Long = System.currentTimeMillis()
): IngredientEntity = IngredientEntity(
    id = id,
    uuid = this.id,
    name = this.name,
    imagePath = this.imagePath,
    isEncrypted = this.isEncrypted,
    createdAtMillis = createdAtMillis
)

fun OutfitEntity.toOutfit(): Outfit = Outfit(
    id = this.uuid,
    name = this.name,
    imagePath = this.imagePath,
    isEncrypted = this.isEncrypted
)

fun Outfit.toEntity(
    id: Long = 0,
    createdAtMillis: Long = System.currentTimeMillis()
): OutfitEntity = OutfitEntity(
    id = id,
    uuid = this.id,
    name = this.name,
    imagePath = this.imagePath,
    isEncrypted = this.isEncrypted,
    createdAtMillis = createdAtMillis
)
