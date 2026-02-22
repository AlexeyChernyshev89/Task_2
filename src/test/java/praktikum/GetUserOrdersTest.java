package praktikum;

import com.google.gson.Gson;
import io.qameta.allure.Step;
import io.qameta.allure.junit4.DisplayName;
import io.restassured.response.Response;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import praktikum.client.OrderClient;
import praktikum.client.UserClient;
import praktikum.IngredientsResponse;
import praktikum.Order;
import praktikum.User;

import java.util.List;
import java.util.stream.Collectors;

import static org.apache.http.HttpStatus.*;
import static org.hamcrest.Matchers.*;

public class GetUserOrdersTest {

    private OrderClient orderClient;
    private UserClient userClient;
    private User user;
    private String accessToken;
    private List<String> validIngredientIds;

    @Before
    @Step("Подготовка тестовых данных: создание пользователя и заказа")
    public void setUp() {
        orderClient = new OrderClient();
        userClient = new UserClient();

        user = User.getRandomUser();
        Response createResponse = createUser(user);
        accessToken = extractAccessToken(createResponse);

        // Получаем валидные ID ингредиентов
        validIngredientIds = fetchValidIngredientIds();

        // Создаем заказ для пользователя
        createTestOrder();
    }

    @Step("Отправка запроса на создание пользователя")
    private Response createUser(User user) {
        return userClient.createUser(user);
    }

    @Step("Извлечение accessToken из ответа")
    private String extractAccessToken(Response response) {
        return response.path("accessToken");
    }

    @Step("Получение валидных ID ингредиентов")
    private List<String> fetchValidIngredientIds() {
        try {
            Response ingredientsResponse = getIngredients();
            Gson gson = new Gson();
            IngredientsResponse ingredients = gson.fromJson(ingredientsResponse.asString(), IngredientsResponse.class);

            if (ingredients.isSuccess() && ingredients.getData() != null && !ingredients.getData().isEmpty()) {
                return ingredients.getData().stream()
                        .map(IngredientsResponse.IngredientData::get_id)
                        .limit(2)
                        .collect(Collectors.toList());
            }
        } catch (Exception e) {
            // Игнорируем, используем пустой список
        }
        return List.of();
    }

    @Step("Отправка запроса на получение списка ингредиентов")
    private Response getIngredients() {
        return orderClient.getIngredients();
    }

    @Step("Создание тестового заказа для пользователя")
    private void createTestOrder() {
        if (validIngredientIds != null && !validIngredientIds.isEmpty()) {
            Order order = new Order(validIngredientIds);
            orderClient.createOrderWithAuth(order, accessToken);
        }
    }

    @After
    @Step("Очистка: удаление пользователя после теста")
    public void tearDown() {
        if (accessToken != null) {
            userClient.deleteUser(accessToken);
        }
    }

    @Test
    @DisplayName("Получение заказов авторизованного пользователя")
    public void testGetUserOrdersWithAuthSuccess() {
        Response response = getUserOrdersWithAuth(accessToken);

        verifyUserOrdersResponse(response);
    }

    @Step("Отправка запроса на получение заказов с авторизацией")
    private Response getUserOrdersWithAuth(String token) {
        return orderClient.getUserOrdersWithAuth(token);
    }

    @Step("Проверка успешного получения заказов")
    private void verifyUserOrdersResponse(Response response) {
        response.then()
                .statusCode(SC_OK)
                .body("success", is(true))
                .body("orders", notNullValue())
                .body("total", notNullValue())
                .body("totalToday", notNullValue());
    }

    @Test
    @DisplayName("Получение заказов без авторизации возвращает ошибку")
    public void testGetUserOrdersWithoutAuthFails() {
        Response response = getUserOrdersWithoutAuth();

        verifyUnauthorizedError(response);
    }

    @Step("Отправка запроса на получение заказов без авторизации")
    private Response getUserOrdersWithoutAuth() {
        return orderClient.getUserOrdersWithoutAuth();
    }

    @Step("Проверка ошибки авторизации")
    private void verifyUnauthorizedError(Response response) {
        response.then()
                .statusCode(SC_UNAUTHORIZED)
                .body("success", is(false))
                .body("message", equalTo("You should be authorised"));
    }
}