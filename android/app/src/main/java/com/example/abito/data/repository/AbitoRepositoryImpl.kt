package com.example.abito.data.repository

import com.example.abito.data.remote.bodyOrThrow
import com.example.abito.data.remote.generated.api.AuthApi
import com.example.abito.data.remote.generated.api.GoalsApi
import com.example.abito.data.remote.generated.model.CreateGoalRequestDto
import com.example.abito.data.remote.generated.model.LoginRequestDto
import com.example.abito.data.remote.generated.model.RegisterRequestDto
import com.example.abito.data.remote.toDomain
import com.example.abito.data.remote.toDto
import com.example.abito.domain.auth.AuthData
import com.example.abito.domain.model.Goal
import com.example.abito.domain.model.GoalId
import com.example.abito.domain.model.GoalType
import com.example.abito.domain.model.Streak
import com.example.abito.domain.model.StreakId
import com.example.abito.domain.repository.AbitoRepository
import com.example.abito.domain.util.Resource
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject

class AbitoRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val goalsApi: GoalsApi,
) : AbitoRepository {
    override suspend fun register(username: String, email: String, password: String): Resource<AuthData> {
        return try {
            Resource.Success(
                data = authApi.register(
                    RegisterRequestDto(
                        username = username,
                        email = email,
                        password = password
                    )
                ).bodyOrThrow().toDomain()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e.toErrorMessage())
        }
    }

    override suspend fun login(username: String, password: String): Resource<AuthData> {
        return try {
            Resource.Success(
                data = authApi.login(
                    LoginRequestDto(
                        username = username,
                        password = password
                    )
                ).bodyOrThrow().toDomain()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e.toErrorMessage())
        }
    }

    override suspend fun getGoals(): Resource<List<Goal>> {
        return try {
            Resource.Success(
                data = goalsApi.getAllGoalsForUser().bodyOrThrow().map { it.toDomain() }
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e.toErrorMessage())
        }
    }

    override suspend fun getGoal(goalId: GoalId): Resource<Goal> {
        return try {
            Resource.Success(
                data = goalsApi.getGoalById(goalId.value).bodyOrThrow().toDomain()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e.toErrorMessage())
        }
    }

    override suspend fun createGoal(title: String, type: GoalType): Resource<Goal> {
        return try {
            Resource.Success(
                data = goalsApi.createGoal(CreateGoalRequestDto(title = title, type = type.toDto()))
                    .bodyOrThrow()
                    .toDomain()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e.toErrorMessage())
        }
    }

    override suspend fun deleteGoal(goalId: GoalId): Resource<Goal> {
        return try {
            Resource.Success(
                data = goalsApi.deleteGoal(goalId.value).bodyOrThrow().toDomain()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e.toErrorMessage())
        }
    }

    override suspend fun createStreak(goalId: GoalId): Resource<Streak> {
        return try {
            Resource.Success(
                data = goalsApi.createStreak(goalId.value).bodyOrThrow().toDomain()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e.toErrorMessage())
        }
    }

    override suspend fun updateStartStreak(goalId: GoalId, streakId: StreakId): Resource<Streak> {
        return try {
            Resource.Success(
                data = goalsApi.updateStreak(goalId.value, streakId.value).bodyOrThrow().toDomain()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e.toErrorMessage())
        }
    }

    override suspend fun endStopStreak(goalId: GoalId, streakId: StreakId): Resource<Streak> {
        return try {
            Resource.Success(
                data = goalsApi.endStreak(goalId.value, streakId.value).bodyOrThrow().toDomain()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e.toErrorMessage())
        }
    }
}

private fun Exception.toErrorMessage(): String = when (this) {
    is HttpException -> {
        val body = response()?.errorBody()?.string()
        try {
            JSONObject(body ?: "").optString("message", "UNKNOWN_ERROR")
        } catch (_: Exception) {
            "UNKNOWN_ERROR"
        }
    }

    is SocketTimeoutException -> "REQUEST_TIMEOUT"
    is IOException -> "NETWORK_ERROR"
    else -> "UNKNOWN_ERROR"
}
