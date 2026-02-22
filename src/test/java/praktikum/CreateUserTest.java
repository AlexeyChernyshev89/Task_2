package praktikum;

import io.qameta.allure.Step;
import io.qameta.allure.junit4.DisplayName;
import io.restassured.response.Response;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import praktikum.client.UserClient;
import praktikum.User;

import static org.apache.http.HttpStatus.*;
import static org.hamcrest.Matchers.*;

public class CreateUserTest {

    private UserClient userClient;
    private User user;
    private String accessToken;

    @Before
    @Step("Подготовка тестовых данных: создание уникального пользователя")
    public void setUp() {
        userClient = new UserClient();
        user = User.getRandomUser();
    }

    @After
    @Step("Очистка: удаление пользователя после теста")
    public void tearDown() {
        if (accessToken != null) {
            userClient.deleteUser(accessToken);
        }
    }

    @Test
    @DisplayName("Успешное создание уникального пользователя")
    public void testCreateUniqueUserSuccess() {
        Response response = createUser(user);

        verifyUserCreatedSuccessfully(response, user);

        accessToken = extractAccessToken(response);
    }

    @Step("Отправка запроса на создание пользователя")
    private Response createUser(User user) {
        return userClient.createUser(user);
    }

    @Step("Проверка успешного создания пользователя")
    private void verifyUserCreatedSuccessfully(Response response, User expectedUser) {
        response.then()
                .statusCode(SC_OK)
                .body("success", is(true))
                .body("user.email", equalTo(expectedUser.getEmail()))
                .body("user.name", equalTo(expectedUser.getName()))
                .body("accessToken", notNullValue())
                .body("refreshToken", notNullValue());
    }

    @Step("Извлечение accessToken из ответа")
    private String extractAccessToken(Response response) {
        return response.path("accessToken");
    }

    @Test
    @DisplayName("Ошибка при создании уже зарегистрированного пользователя")
    public void testCreateDuplicateUserFails() {
        // Создаем пользователя первый раз
        Response firstResponse = createUser(user);
        accessToken = extractAccessToken(firstResponse);
        verifyUserCreatedSuccessfully(firstResponse, user);

        // Пытаемся создать его снова
        Response duplicateResponse = createUser(user);

        verifyDuplicateUserError(duplicateResponse);
    }

    @Step("Проверка ошибки при создании дубликата пользователя")
    private void verifyDuplicateUserError(Response response) {
        response.then()
                .statusCode(SC_FORBIDDEN)
                .body("success", is(false))
                .body("message", equalTo("User already exists"));
    }

    @Test
    @DisplayName("Ошибка при создании пользователя без email")
    public void testCreateUserWithoutEmailFails() {
        user.setEmail(null);

        Response response = createUser(user);

        verifyRequiredFieldsError(response);
    }

    @Test
    @DisplayName("Ошибка при создании пользователя без password")
    public void testCreateUserWithoutPasswordFails() {
        user.setPassword(null);

        Response response = createUser(user);

        verifyRequiredFieldsError(response);
    }

    @Test
    @DisplayName("Ошибка при создании пользователя без name")
    public void testCreateUserWithoutNameFails() {
        user.setName(null);

        Response response = createUser(user);

        verifyRequiredFieldsError(response);
    }

    @Step("Проверка ошибки о необходимости заполнить все поля")
    private void verifyRequiredFieldsError(Response response) {
        response.then()
                .statusCode(SC_FORBIDDEN)
                .body("success", is(false))
                .body("message", equalTo("Email, password and name are required fields"));
    }
}