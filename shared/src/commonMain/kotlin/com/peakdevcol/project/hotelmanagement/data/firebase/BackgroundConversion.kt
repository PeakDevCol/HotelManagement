package com.peakdevcol.project.hotelmanagement.data.firebase

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/*
 * Decision of 2026-12-27 (RNF-01): Firestore reads on its own threads, but turning its documents into
 * entities happens where the result is collected, which is the thread that draws the screen. The
 * repositories go through here, so a modest computer does not stop drawing while it converts.
 */

/** Like `map`, with [convert] and everything before it off the main thread. */
internal fun <Snapshot, Entity> Flow<Snapshot>.mapInBackground(convert: suspend (Snapshot) -> Entity): Flow<Entity> =
    map(convert).flowOn(Dispatchers.Default)

/** The same for the lists that are read once. */
internal suspend fun <Entity> convertInBackground(convert: suspend () -> Entity): Entity = withContext(Dispatchers.Default) { convert() }
