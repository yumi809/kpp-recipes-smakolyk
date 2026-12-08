package ua.chnu.kpp.recipes.data.auth

import ua.chnu.kpp.recipes.data.auth.dto.LoginResponseDto
import ua.chnu.kpp.recipes.data.auth.dto.UserDto
import ua.chnu.kpp.recipes.domain.common.DataError
import ua.chnu.kpp.recipes.ui.login.LoginFailure
import ua.chnu.kpp.recipes.ui.login.toLoginFailure
import ua.chnu.kpp.recipes.testing.testUser
import kotlin.test.Test
import kotlin.test.assertEquals

class AuthMappersTest {

    @Test
    fun loginResponse_toDomain_dropsTokens() {
        val dto = LoginResponseDto(
            id = 1, username = "emilys", email = "emily.johnson@x.dummyjson.com",
            firstName = "Emily", lastName = "Johnson", image = "https://dummyjson.com/icon/emilys/128",
            accessToken = "access", refreshToken = "refresh",
        )

        assertEquals(testUser, dto.toDomain())
    }

    @Test
    fun userDto_toDomain_mapsImageToAvatar() {
        val dto = UserDto(id = 2, username = "michaelw", image = "avatar.png")

        val user = dto.toDomain()

        assertEquals(2, user.id)
        assertEquals("michaelw", user.username)
        assertEquals("avatar.png", user.avatarUrl)
        assertEquals("", user.email)
    }

    @Test
    fun dataError_toLoginFailure() {
        assertEquals(LoginFailure.INVALID_CREDENTIALS, DataError.InvalidCredentials.toLoginFailure())
        assertEquals(LoginFailure.INVALID_CREDENTIALS, DataError.Unauthorized.toLoginFailure())
        assertEquals(LoginFailure.NO_CONNECTION, DataError.Network.toLoginFailure())
        assertEquals(LoginFailure.SERVER, DataError.Server(500).toLoginFailure())
        assertEquals(LoginFailure.UNKNOWN, DataError.Unknown("boom").toLoginFailure())
    }
}
