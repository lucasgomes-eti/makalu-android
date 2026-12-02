package eti.lucasgomes.makalu.shared.network

import eti.lucasgomes.makalu.shared.settings.FakeSettingsDataStore
import io.ktor.client.HttpClient
import io.mockk.mockk
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class HttpClientManagerTest {

    private val manager = HttpClientManager(
        mkLogger = mockk(relaxed = true),
        dataStore = FakeSettingsDataStore(),
        logoutUseCase = mockk(relaxed = true)
    )

    @Test
    fun `getClient returns the same client on repeated calls`() {
        val first = manager.getClient()

        val second = manager.getClient()

        assertSame(first, second)
    }

    @Test
    fun `concurrent first calls share a single client`() {
        val threadCount = 8
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(threadCount)
        try {
            val clients = (1..threadCount).map {
                pool.submit<HttpClient> {
                    start.await()
                    manager.getClient()
                }
            }

            start.countDown()

            assertEquals(1, clients.map { it.get(5, TimeUnit.SECONDS) }.distinct().size)
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun `installAuth replaces the cached client with a new one`() {
        val before = manager.getClient()

        manager.installAuth()

        assertNotSame(before, manager.getClient())
    }
}
