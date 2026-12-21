package com.example.abito.data.remote

import com.example.abito.data.remote.generated.model.AuthResponseDto
import com.example.abito.data.remote.generated.model.CreateGoalResponseDto
import com.example.abito.data.remote.generated.model.CreateStreakResponseDto
import com.example.abito.data.remote.generated.model.DeleteGoalResponseDto
import com.example.abito.data.remote.generated.model.GetAllGoalsResponseDto
import com.example.abito.data.remote.generated.model.GoalResponseDto
import com.example.abito.domain.auth.AuthData
import com.example.abito.domain.model.Goal
import com.example.abito.domain.model.GoalId
import com.example.abito.domain.model.GoalType
import com.example.abito.domain.model.Streak
import com.example.abito.domain.model.StreakId
import retrofit2.HttpException
import retrofit2.Response
import java.time.Instant
import com.example.abito.data.remote.generated.model.GoalType as GoalTypeDto
import com.example.abito.data.remote.generated.model.Streak as StreakDto

// Converts the client generated from api/openapi.json (data.remote.generated) into domain
// models. Generated types must not leave the data layer.

/**
 * Returns the body of a successful response. Throws [HttpException] for a non-2xx response,
 * as a Retrofit method returning the body directly would.
 */
internal fun <T> Response<T>.bodyOrThrow(): T {
    if (!isSuccessful) throw HttpException(this)
    return body() ?: throw IllegalStateException("Response ${code()} has no body")
}

internal fun AuthResponseDto.toDomain(): AuthData = AuthData(
    userId = userId,
    username = username,
    accessToken = accessToken,
    refreshToken = refreshToken,
)

internal fun GoalType.toDto(): GoalTypeDto = GoalTypeDto.valueOf(name)

private fun GoalTypeDto.toDomain(): GoalType = GoalType.valueOf(name)

internal fun GetAllGoalsResponseDto.toDomain(): Goal = Goal(
    id = GoalId(id),
    title = title,
    type = type.toDomain(),
    activeStreak = activeStreak?.toDomain(),
    previousStreaks = emptyList(),
)

internal fun GoalResponseDto.toDomain(): Goal = Goal(
    id = GoalId(id),
    title = title,
    type = type.toDomain(),
    activeStreak = activeStreak?.toDomain(),
    previousStreaks = previousStreaks.map { it.toDomain() },
)

internal fun CreateGoalResponseDto.toDomain(): Goal = Goal(
    id = GoalId(id),
    title = title,
    type = type.toDomain(),
    activeStreak = null,
    previousStreaks = null,
)

internal fun DeleteGoalResponseDto.toDomain(): Goal = Goal(
    id = GoalId(id),
    title = title,
    type = type.toDomain(),
    activeStreak = null,
    previousStreaks = null,
)

internal fun StreakDto.toDomain(): Streak = Streak(
    id = StreakId(id),
    createdAt = Instant.parse(createdAt),
    updatedAt = updatedAt?.let { Instant.parse(it) },
    goalId = GoalId(goalId),
)

internal fun CreateStreakResponseDto.toDomain(): Streak = Streak(
    id = StreakId(id),
    createdAt = Instant.parse(createdAt),
    updatedAt = updatedAt?.let { Instant.parse(it) },
    goalId = GoalId(goalId),
)
