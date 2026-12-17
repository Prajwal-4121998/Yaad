package com.example.yaad.feature.search.data

import com.example.yaad.feature.search.domain.Probe
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileProbeStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val dispatcher = StandardTestDispatcher()

    private class FakeContext(private val filesDir: File) : android.content.ContextWrapper(null) {
        override fun getFilesDir(): File = filesDir
    }

    @Test
    fun roundTrip_savesAndLoadsProbes() = runTest(dispatcher) {
        val context = FakeContext(tempFolder.root)
        val store = FileProbeStore(context, dispatcher)

        val probes = listOf(Probe("What is note 1?", 1L), Probe("What is note 2?", 2L))
        store.save(probes)

        val loaded = store.load()
        assertEquals(probes, loaded)
    }

    @Test
    fun missingFile_returnsEmptyList() = runTest(dispatcher) {
        val context = FakeContext(tempFolder.root)
        val store = FileProbeStore(context, dispatcher)

        val loaded = store.load()
        assertEquals(emptyList<Probe>(), loaded)
    }

    @Test
    fun corruptFile_returnsEmptyList() = runTest(dispatcher) {
        val context = FakeContext(tempFolder.root)
        val file = File(context.filesDir, "probes.json")
        file.writeText("corrupt json{{{")

        val store = FileProbeStore(context, dispatcher)
        val loaded = store.load()
        assertEquals(emptyList<Probe>(), loaded)
    }
}
