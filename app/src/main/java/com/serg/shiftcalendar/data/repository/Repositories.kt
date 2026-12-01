package com.serg.shiftcalendar.data.repository

import com.serg.shiftcalendar.data.db.*
import com.serg.shiftcalendar.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class ShiftTypeRepository(private val dao: ShiftTypeDao) {
    fun observeAll(): Flow<List<ShiftType>> =
        dao.getAll().map { list -> list.map { ShiftType(it.id, it.name, it.color, it.shortLabel) } }

    suspend fun upsert(s: ShiftType): Long {
        return if (s.id == 0L) dao.insert(ShiftTypeEntity(0, s.name, s.color, s.shortLabel))
        else { dao.update(ShiftTypeEntity(s.id, s.name, s.color, s.shortLabel)); s.id }
    }
    suspend fun delete(s: ShiftType) = dao.delete(ShiftTypeEntity(s.id, s.name, s.color, s.shortLabel))
}

class ScheduleRepository(private val dao: ScheduleDao) {
    fun observeAll(): Flow<List<Schedule>> =
        dao.getAll().map { list -> list.map { Schedule(it.id, it.name, it.cycleCsv.split(",").filter { x -> x.isNotBlank() }.map { x -> x.trim().toLong() }, it.startDateEpoch?.let { d -> LocalDate.ofEpochDay(d) }) } }

    suspend fun getById(id: Long): Schedule? = dao.getById(id)?.let { s ->
        Schedule(s.id, s.name, s.cycleCsv.split(",").filter { it.isNotBlank() }.map { it.trim().toLong() }, s.startDateEpoch?.let { LocalDate.ofEpochDay(it) })
    }

    suspend fun upsert(s: Schedule): Long {
        val e = ScheduleEntity(s.id, s.name, s.cycle.joinToString(","), s.startDate?.toEpochDay())
        return if (s.id == 0L) dao.insert(e) else { dao.update(e); s.id }
    }
    suspend fun delete(s: Schedule) = dao.delete(ScheduleEntity(s.id, s.name, s.cycle.joinToString(","), s.startDate?.toEpochDay()))
}

class ProfileRepository(private val dao: ProfileDao) {
    fun observeAll(): Flow<List<Profile>> =
        dao.getAll().map { list -> list.map { Profile(it.id, it.name, it.scheduleId, LocalDate.ofEpochDay(it.startDateEpoch)) } }

    suspend fun getById(id: Long): Profile? = dao.getById(id)?.let { Profile(it.id, it.name, it.scheduleId, LocalDate.ofEpochDay(it.startDateEpoch)) }

    suspend fun upsert(p: Profile): Long {
        val e = ProfileEntity(p.id, p.name, p.scheduleId, p.startDate.toEpochDay())
        return if (p.id == 0L) dao.insert(e) else { dao.update(e); p.id }
    }
    suspend fun delete(p: Profile) = dao.delete(ProfileEntity(p.id, p.name, p.scheduleId, p.startDate.toEpochDay()))
}
