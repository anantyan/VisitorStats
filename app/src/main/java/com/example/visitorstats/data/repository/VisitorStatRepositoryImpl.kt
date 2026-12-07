package com.example.visitorstats.data.repository

import com.example.visitorstats.data.local.dao.VisitorStatDao
import com.example.visitorstats.data.mapper.toDomain
import com.example.visitorstats.data.mapper.toEntity
import com.example.visitorstats.data.remote.api.VisitorStatApiService
import com.example.visitorstats.di.IoDispatcher
import com.example.visitorstats.domain.model.AppResult
import com.example.visitorstats.domain.model.SaveResult
import com.example.visitorstats.domain.model.VisitorStat
import com.example.visitorstats.domain.repository.VisitorStatRepository
import com.google.gson.JsonParseException
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject

class VisitorStatRepositoryImpl @Inject constructor(
    private val apiService: VisitorStatApiService,
    private val dao: VisitorStatDao,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : VisitorStatRepository {

    override suspend fun fetchVisitorStats(): AppResult<List<VisitorStat>> = withContext(ioDispatcher) {
        try {
            val response = apiService.getVisitorStats()
            if (response.status == false) {
                val msg = response.message?.takeIf { it.isNotBlank() }
                    ?: "Server mengembalikan status gagal."
                return@withContext AppResult.Error(msg)
            }
            val items = response.data
                .orEmpty()
                .filterNotNull()
                .mapIndexed { index, dto -> dto.toDomain(index) }
            AppResult.Success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownHostException) {
            AppResult.Error("Tidak ada koneksi internet. Periksa jaringan Anda.", e)
        } catch (e: SocketTimeoutException) {
            AppResult.Error("Koneksi timeout saat mengambil data statistik.", e)
        } catch (e: IOException) {
            AppResult.Error("Gangguan jaringan saat menghubungi server.", e)
        } catch (e: HttpException) {
            AppResult.Error("Server merespons dengan kode error ${e.code()}.", e)
        } catch (e: JsonSyntaxException) {
            AppResult.Error("Format data dari server tidak valid.", e)
        } catch (e: JsonParseException) {
            AppResult.Error("Gagal membaca struktur JSON dari server.", e)
        } catch (e: Exception) {
            AppResult.Error(e.localizedMessage ?: "Terjadi kesalahan yang tidak terduga.", e)
        }
    }

    override fun observeSavedIds(): Flow<Set<Int>> {
        return dao.observeSavedIds().map { it.toSet() }
    }

    override suspend fun saveVisitorStat(stat: VisitorStat): SaveResult = withContext(ioDispatcher) {
        val insertedRowId = dao.insertIgnore(stat.toEntity())
        if (insertedRowId != -1L) {
            SaveResult.Saved
        } else {
            SaveResult.AlreadySaved
        }
    }

    override suspend fun clearAllSavedStats() = withContext(ioDispatcher) {
        dao.deleteAll()
    }
}
