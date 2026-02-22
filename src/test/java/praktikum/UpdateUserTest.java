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

public class UpdateUserTest {

    private UserClient userClient;
    private User user;
    private String accessToken;

    @Before
    @Step("Подготовка тестовых данных: создание пользователя")
    public void setUp() {
        userClient = new UserClient();
        user = User.getRandomUser();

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
    @DisplayName("Изменение email с авторизацией")
    public void testUpdateEmailWithAuthSuccess() {
        String newEmail = "newemail" + System.currentTimeMillis() + "@test.com";
        user.setEmail(newEmail);

        Response response = updateUserWithAuth(user, accessToken);

        verifySuccessfulUpdate(response, newEmail, user.getName());

        // Проверяем, что можно залогиниться с новым email
        verifyLoginWithNewCredentials(newEmail, user.getPassword());
    }

    @Step("Отправка запроса на обновление пользователя с авторизацией")
    private Response updateUserWithAuth(User user, String token) {
        return userClient.updateUser(user, token);
    }

    @Step("Проверка успешного обновления данных")
    private void verifySuccessfulUpdate(Response response, String expectedEmail, String expectedName) {
        response.then()
                .statusCode(SC_OK)
                .body("success", is(true))
                .body("user.email", equalTo(expectedEmail))
                .body("user.name", equalTo(expectedName));
    }

    @Step("Проверка возможности логина с новыми данными")
    private void verifyLoginWithNewCredentials(String email, String password) {
        UserCredentials credentials = new UserCredentials(email, password);
        Response loginResponse = userClient.loginUser(credentials);
        loginResponse.then().statusCode(SC_OK);
    }

    @Test
    @DisplayName("Изменение name с авторизацией")
    public void testUpdateNameWithAuthSuccess() {
        String newName = "NewName" + System.currentTimeMillis();
        user.setName(newName);

        Response response = updateUserWithAuth(user, accessToken);

        verifySuccessfulUpdate(response, user.getEmail(), newName);
    }

    @Test
    @DisplayName("Изменение password с авторизацией")
    public void testUpdatePasswordWithAuthSuccess() {
        String newPassword = "newpassword123";
        user.setPassword(newPassword);

        Response response = updateUserWithAuth(user, accessToken);

        verifySuccessfulUpdate(response, user.getEmail(), user.getName());

        // Проверяем, что можно залогиниться с новым паролем
        verifyLoginWithNewCredentials(user.getEmail(), newPassword);
    }

    @Test
    @DisplayName("Изменение email без авторизации возвращает ошибку")
    public void testUpdateEmailWithoutAuthFails() {
        user.setEmail("newemail@test.com");

        Response response = updateUserWithoutAuth(user);

        verifyUnauthorizedError(response);
    }

    @Step("Отправка запроса на обновление пользователя без авторизации")
    private Response updateUserWithoutAuth(User user) {
        return userClient.updateUserWithoutAuth(user);
    }

    @Step("Проверка ошибки авторизации")
    private void verifyUnauthorizedError(Response response) {
        response.then()
                .statusCode(SC_UNAUTHORIZED)
                .body("success", is(false))
                .body("message", equalTo("You should be authorised"));
    }

    @Test
    @DisplayName("Изменение name без авторизации возвращает ошибку")
    public void testUpdateNameWithoutAuthFails() {
        user.setName("NewName");

        Response response = updateUserWithoutAuth(user);

        verifyUnauthorizedError(response);
    }
}