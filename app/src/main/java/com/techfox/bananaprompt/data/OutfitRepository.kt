@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.techfox.bananaprompt.data

import android.content.Context
import com.techfox.bananaprompt.data.db.AppDatabase
import com.techfox.bananaprompt.data.db.OutfitEntity_
import com.techfox.bananaprompt.data.db.toEntity
import com.techfox.bananaprompt.data.db.toOutfit
import io.objectbox.kotlin.toFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

/**
 * ObjectBox-backed repository for outfits stored under `filesDir/outfits`.
 */
object OutfitRepository {

    fun saveOutfits(context: Context, outfits: List<Outfit>) {
        val db = AppDatabase.getInstance(context)
        val box = db.outfitBox
        db.boxStore.runInTx {
            val existingByUuid = box.all.associateBy { it.uuid }
            val newUuids = outfits.map { it.id }.toSet()

            val toRemove = existingByUuid.filterKeys { it !in newUuids }.values
            if (toRemove.isNotEmpty()) {
                box.remove(toRemove)
            }

            val toPut = outfits.mapIndexed { index, outfit ->
                val existing = existingByUuid[outfit.id]
                outfit.toEntity(
                    id = existing?.id ?: 0,
                    createdAtMillis = existing?.createdAtMillis?.takeIf { it > 0 }
                        ?: (System.currentTimeMillis() - index * 10L)
                )
            }
            box.put(toPut)
        }
    }

    fun loadOutfits(context: Context): List<Outfit> {
        val box = AppDatabase.getInstance(context).outfitBox
        return box.query()
            .orderDesc(OutfitEntity_.createdAtMillis)
            .orderDesc(OutfitEntity_.id)
            .build()
            .find()
            .map { it.toOutfit() }
    }

    fun observeOutfits(context: Context): Flow<List<Outfit>> =
        AppDatabase.getInstance(context).outfitBox.query()
            .orderDesc(OutfitEntity_.createdAtMillis)
            .orderDesc(OutfitEntity_.id)
            .build()
            .subscribe()
            .toFlow()
            .map { list -> list.map { it.toOutfit() } }

    fun deleteOutfit(context: Context, outfitId: String) {
        val box = AppDatabase.getInstance(context).outfitBox
        val toDelete = box.query(OutfitEntity_.uuid.equal(outfitId)).build().findFirst()
        if (toDelete != null) {
            val file = File(context.filesDir, "outfits/${toDelete.imagePath}")
            if (file.exists()) file.delete()
            box.remove(toDelete.id)
        }
    }

    fun addOutfit(context: Context, outfit: Outfit) {
        val box = AppDatabase.getInstance(context).outfitBox
        val existing = box.query(OutfitEntity_.uuid.equal(outfit.id)).build().findFirst()
        box.put(
            outfit.toEntity(
                id = existing?.id ?: 0,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun getOutfitById(context: Context, outfitId: String): Outfit? {
        val box = AppDatabase.getInstance(context).outfitBox
        return box.query(OutfitEntity_.uuid.equal(outfitId))
            .build()
            .findFirst()
            ?.toOutfit()
    }

    fun getOutfitsByIds(context: Context, outfitIds: List<String>): List<Outfit> {
        if (outfitIds.isEmpty()) return emptyList()
        val byId = loadOutfits(context).associateBy { it.id }
        return outfitIds.distinct().mapNotNull { byId[it] }
    }
}
