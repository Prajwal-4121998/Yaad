package com.example.yaad.feature.search.data.db

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(entities = [Chunk::class], version = 1, exportSchema = true)
abstract class IndexDb : RoomDatabase() {
    abstract fun chunkDao(): ChunkDao
}
