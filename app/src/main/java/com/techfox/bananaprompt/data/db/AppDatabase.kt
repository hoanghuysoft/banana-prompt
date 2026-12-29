package com.techfox.bananaprompt.data.db

import android.content.Context
import io.objectbox.Box
import io.objectbox.BoxStore

/**
 * ObjectBox database wrapper providing access to typed boxes and handling initialization.
 */
class AppDatabase(val boxStore: BoxStore) {
    val promptBox: Box<PromptEntity> get() = boxStore.boxFor(PromptEntity::class.java)
    val ingredientBox: Box<IngredientEntity> get() = boxStore.boxFor(IngredientEntity::class.java)
    val outfitBox: Box<OutfitEntity> get() = boxStore.boxFor(OutfitEntity::class.java)

    fun close() {
        if (!boxStore.isClosed) {
            boxStore.close()
        }
    }

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: build(context.applicationContext).also { instance = it }
            }
        }

        fun build(context: Context): AppDatabase {
            val boxStore = MyObjectBox.builder()
                .androidContext(context.applicationContext)
                .build()
            JsonToObjectBoxMigrator.migrateIfNeeded(context, boxStore)
            return AppDatabase(boxStore)
        }
    }
}
