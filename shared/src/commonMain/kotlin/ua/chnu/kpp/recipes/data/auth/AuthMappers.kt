package ua.chnu.kpp.recipes.data.auth

import ua.chnu.kpp.recipes.data.auth.dto.LoginResponseDto
import ua.chnu.kpp.recipes.data.auth.dto.UserDto
import ua.chnu.kpp.recipes.domain.auth.UserProfile

/** DTO of the sign-in response -> domain profile (tokens stay in the data layer). */
internal fun LoginResponseDto.toDomain() = UserProfile(
    id = id,
    username = username,
    firstName = firstName,
    lastName = lastName,
    email = email,
    avatarUrl = image,
)

/** DTO of `/auth/me` -> domain profile. */
internal fun UserDto.toDomain() = UserProfile(
    id = id,
    username = username,
    firstName = firstName,
    lastName = lastName,
    email = email,
    avatarUrl = image,
)
