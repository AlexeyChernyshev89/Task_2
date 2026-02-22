package praktikum;

import io.qameta.allure.Step;
import io.qameta.allure.junit4.DisplayName;
import io.restassured.response.Response;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import praktikum.client.UserClient;
import praktikum.User;
import praktikum.UserCredentials;

import static org.apache.http.HttpStatus.*;
import static org.hamcrest.Matchers.*;

public class LoginUserTest {

    private UserClient userClient;
    private User user;
    private String accessToken;

    @Before
    @Step("Подготовка тестовых данных: создание пользователя для логина")
    public void setUp() {
        userClient = new UserClient();
        user = User.getRandomUser();

        // Создаем пользователя для тестов логина
        Response createResponse = createUser(user);
        accessToken = extractAccessToken(createResponse);
    }

    @Step("Отправка запроса на создание пользователя")
    private Response createUser(User user) {
        return userClient.createUser(user);
    }

    @Step("Извлечение accessToken из ответа")
    private String extractAccessToken(Response response) {
        return response.path("accessToken");
    }

    @After
    @Step("Очистка: удаление пользователя после теста")
    public void tearDown() {
        if (accessToken != null) {
            userClient.deleteUser(accessToken);
        }
    }

    @Test
    @DisplayName("Успешный логин под существующим пользователем")
    public void testLoginExistingUserSuccess() {
        UserCredentials credentials = UserCredentials.fromUser(user);

        Response response = loginUser(credentials);

        verifySuccessfulLogin(response, user);
    }

    @Step("Отправка запроса на логин")
    private Response loginUser(UserCredentials credentials) {
        return userClient.loginUser(credentials);
    }

    @Step("Проверка успешного логина")
    private void verifySuccessfulLogin(Response response, User expectedUser) {
        response.then()
                .statusCode(SC_OK)
                .body("success", is(true))
                .body("user.email", equalTo(expectedUser.getEmail()))
                .body("user.name", equalTo(expectedUser.getName()))
                .body("accessToken", notNullValue())
                .body("refreshToken", notNullValue());
    }

    @Test
    @DisplayName("Ошибка логина с неверным email")
    public void testLoginWithWrongEmailFails() {
        UserCredentials credentials = new UserCredentials("wrong@email.com", user.getPassword());

        Response response = loginUser(credentials);

        verifyLoginError(response);
    }

    @Test
    @DisplayName("Ошибка логина с неверным паролем")
    public void testLoginWithWrongPasswordFails() {
        UserCredentials credentials = new UserCredentials(user.getEmail(), "wrongpassword");

        Response response = loginUser(credentials);

        verifyLoginError(response);
    }

    @Test
    @DisplayName("Ошибка логина с пустым email")
    public void testLoginWithEmptyEmailFails() {
        UserCredentials credentials = new UserCredentials("", user.getPassword());

        Response response = loginUser(credentials);

        verifyLoginError(response);
    }

    @Step("Проверка ошибки логина")
    private void verifyLoginError(Response response) {
        response.then()
                .statusCode(SC_UNAUTHORIZED)
                .body("success", is(false))
                .body("message", equalTo("email or password are incorrect"));
    }
}