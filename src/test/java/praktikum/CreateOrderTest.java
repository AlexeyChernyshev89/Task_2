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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.apache.http.HttpStatus.*;
import static org.hamcrest.Matchers.*;

public class CreateOrderTest {

    private OrderClient orderClient;
    private UserClient userClient;
    private User user;
    private String accessToken;
    private List<String> validIngredientIds;

    @Before
    @Step("Подготовка тестовых данных: создание пользователя и получение ингредиентов")
    public void setUp() {
        orderClient = new OrderClient();
        userClient = new UserClient();

        // Создаем пользователя для авторизованных тестов
        user = User.getRandomUser();
        Response createResponse = createUser(user);
        accessToken = extractAccessToken(createResponse);

        // Получаем валидные ID ингредиентов
        validIngredientIds = fetchValidIngredientIds();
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
            String jsonResponse = ingredientsResponse.asString();
            Gson gson = new Gson();
            IngredientsResponse ingredients = gson.fromJson(jsonResponse, IngredientsResponse.class);

            if (ingredients.isSuccess() && ingredients.getData() != null && !ingredients.getData().isEmpty()) {
                return ingredients.getData().stream()
                        .map(IngredientsResponse.IngredientData::get_id)
                        .limit(2)
                        .collect(Collectors.toList());
            }
        } catch (Exception e) {
            // Если не удалось получить ингредиенты, используем запасные ID
        }

        // Запасные ID из документации
        return Arrays.asList("60d3b41abdacab0026a733c6", "609646e4dc916e00276b2870");
    }

    @Step("Отправка запроса на получение списка ингредиентов")
    private Response getIngredients() {
        return orderClient.getIngredients();
    }

    @After
    @Step("Очистка: удаление пользователя после теста")
    public void tearDown() {
        if (accessToken != null) {
            userClient.deleteUser(accessToken);
        }
    }

    @Test
    @DisplayName("Создание заказа с авторизацией и ингредиентами")
    public void testCreateOrderWithAuthAndIngredientsSuccess() {
        Order order = createOrderWithIngredients(validIngredientIds);

        Response response = createOrderWithAuth(order, accessToken);

        verifyOrderCreatedSuccessfully(response);
    }

    @Step("Создание объекта заказа с ингредиентами")
    private Order createOrderWithIngredients(List<String> ingredients) {
        return new Order(ingredients);
    }

    @Step("Отправка запроса на создание заказа с авторизацией")
    private Response createOrderWithAuth(Order order, String token) {
        return orderClient.createOrderWithAuth(order, token);
    }

    @Step("Проверка успешного создания заказа")
    private void verifyOrderCreatedSuccessfully(Response response) {
        response.then()
                .statusCode(SC_OK)
                .body("success", is(true))
                .body("name", notNullValue())
                .body("order.number", notNullValue());
    }

    @Test
    @DisplayName("Создание заказа без авторизации с ингредиентами")
    public void testCreateOrderWithoutAuthWithIngredientsSuccess() {
        Order order = createOrderWithIngredients(validIngredientIds);

        Response response = createOrderWithoutAuth(order);

        verifyOrderCreatedSuccessfully(response);
    }

    @Step("Отправка запроса на создание заказа без авторизации")
    private Response createOrderWithoutAuth(Order order) {
        return orderClient.createOrderWithoutAuth(order);
    }

    @Test
    @DisplayName("Создание заказа с авторизацией без ингредиентов")
    public void testCreateOrderWithAuthWithoutIngredientsFails() {
        Order order = createOrderWithIngredients(Collections.emptyList());

        Response response = createOrderWithAuth(order, accessToken);

        verifyMissingIngredientsError(response);
    }

    @Step("Проверка ошибки отсутствия ингредиентов")
    private void verifyMissingIngredientsError(Response response) {
        response.then()
                .statusCode(SC_BAD_REQUEST)
                .body("success", is(false))
                .body("message", equalTo("Ingredient ids must be provided"));
    }

    @Test
    @DisplayName("Создание заказа с неверным хешем ингредиента")
    public void testCreateOrderWithInvalidHashFails() {
        List<String> invalidIngredients = Arrays.asList("invalidhash123", "wrongid456");
        Order order = createOrderWithIngredients(invalidIngredients);

        Response response = createOrderWithAuth(order, accessToken);

        verifyInvalidHashError(response);
    }

    @Step("Проверка ошибки неверного хеша ингредиента")
    private void verifyInvalidHashError(Response response) {
        response.then()
                .statusCode(SC_INTERNAL_SERVER_ERROR);
    }

    @Test
    @DisplayName("Создание заказа с авторизацией и одним ингредиентом")
    public void testCreateOrderWithAuthAndSingleIngredientSuccess() {
        if (validIngredientIds.size() < 1) {
            return;
        }
        List<String> singleIngredient = validIngredientIds.subList(0, 1);
        Order order = createOrderWithIngredients(singleIngredient);

        Response response = createOrderWithAuth(order, accessToken);

        verifyOrderCreatedSuccessfully(response);
    }
}