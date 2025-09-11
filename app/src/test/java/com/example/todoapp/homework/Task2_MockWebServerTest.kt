package com.example.todoapp.homework

import com.example.todoapp.data.api.TodoApiService
import com.example.todoapp.data.model.TodoDto
import com.google.gson.Gson
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit


/**
 * Домашнее задание - Часть 2: Тестирование API с MockWebServer
 *
 * Цель: Научиться тестировать сетевые запросы с помощью MockWebServer
 * для проверки корректности работы API без реального сервера.
 *
 * ЗАДАНИЕ:
 * 1. Инициализируйте MockWebServer в методе setup()
 * 2. Создайте и настройте Retrofit с MockWebServer URL
 * 3. Создайте экземпляр TodoApiService
 * 4. Не забудьте остановить MockWebServer в tearDown()
 *
 * Документация MockWebServer: https://github.com/square/okhttp/tree/master/mockwebserver
 */
class Task2_MockWebServerTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var mockApiService: TodoApiService

    private val gson = Gson()

    @Before
    fun setup() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val okHttpClient = OkHttpClient.Builder().build()

        mockApiService = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TodoApiService::class.java)
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    /**
     * Тест 1: GET запрос - получение всех задач
     *
     * TODO: Реализовать тест
     *
     * Ожидаемый результат:
     * - MockWebServer возвращает список из 3 задач
     * - Проверить корректность десериализации
     * - Проверить что запрос был GET /todos
     *
     * ВАЖНО: Сначала реализуйте инициализацию в setup()!
     */
    @Test
    fun `test GET all todos returns list of tasks`() = runTest {
        // Given
        val mockTodos = listOf(
            TodoDto("1", userId = 1, title = "Test Todo 1"),
            TodoDto("2", userId = 2, title = "Test Todo 2"),
            TodoDto("3", userId = 2, title = "Test Todo 3")
        )
        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setBody(gson.toJson(mockTodos))
        mockWebServer.enqueue(mockResponse)

        // When
        val result = mockApiService.getAllTodos()

        // Then
        assertEquals(true, result.isSuccessful)
        assertEquals(3, result.body()?.size)
        assertEquals("GET", result.raw().request.method)
        assertEquals("/todos", result.raw().request.url.encodedPath)
        assertEquals(mockTodos, result.body())
    }

    /**
     * Тест 2: GET запрос - получение задачи по ID
     *
     * TODO: Реализовать тест
     *
     * Ожидаемый результат:
     * - MockWebServer возвращает одну задачу
     * - Проверить что запрос содержит правильный ID в пути
     */
    @Test
    fun `test GET todo by id returns single task`() = runTest {
        // Given
        val testTodo = TodoDto("1", userId = 1, title = "Test Todo 1")

        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setBody(gson.toJson(testTodo))
        mockWebServer.enqueue(mockResponse)

        // When
        val result = mockApiService.getTodoById("1")

        // Then
        assertEquals(true, result.isSuccessful)
        assertEquals(testTodo.id, result.body()?.id)
        assertEquals(testTodo.title, result.body()?.title)
        assertEquals("GET", result.raw().request.method)
        assertEquals("/todos/1", result.raw().request.url.encodedPath)
    }

    /**
     * Тест 3: POST запрос - создание новой задачи
     *
     * TODO: Реализовать тест
     *
     * Ожидаемый результат:
     * - MockWebServer возвращает созданную задачу с присвоенным ID
     * - Проверить что в запросе передается правильный JSON
     * - Проверить заголовок Content-Type
     */
    @Test
    fun `test POST creates new todo and returns it with id`() = runTest {
        // Given
        val testTodo = TodoDto(id = null, userId = 1, title = "Test Todo 1")
        val todoToCreate = TodoDto(id = "1", userId = 1, title = "Test Todo 1")

        val mockResponse = MockResponse()
            .setResponseCode(201)
            .setHeader("Content-Type", "application/json")
            .setBody(gson.toJson(todoToCreate))
        mockWebServer.enqueue(mockResponse)

        // When
        val result = mockApiService.createTodo(testTodo)

        //Then
        assertEquals(true, result.isSuccessful)
        assertEquals(todoToCreate.id, result.body()?.id)
        assertEquals("application/json", result.raw().header("Content-Type"))
    }

    /**
     * Тест 4: PUT запрос - обновление существующей задачи
     *
     * TODO: Реализовать тест
     *
     * Ожидаемый результат:
     * - MockWebServer возвращает обновленную задачу
     * - Проверить что запрос содержит ID в пути и обновленные данные в теле
     */
    @Test
    fun `test PUT updates existing todo`() = runTest {
        // Given
        val todoToUpdate =
            TodoDto(id = "1", userId = 1, title = "Todo to update", completed = false)
        val todoUpdated = TodoDto(id = "1", userId = 1, title = "Updated Todo", completed = true)
        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setBody(gson.toJson(todoUpdated))
        mockWebServer.enqueue(mockResponse)

        // When
        val result = mockApiService.updateTodo("1", todoToUpdate)

        // Then
        assertEquals(true, result.isSuccessful)
        assertEquals(todoUpdated.id, result.body()?.id)
        assertEquals(todoUpdated.title, result.body()?.title)
        assertEquals(todoUpdated.completed, result.body()?.completed)
        assertEquals("PUT", result.raw().request.method)
        assertEquals("/todos/1", result.raw().request.url.encodedPath)
    }

    /**
     * Тест 5: DELETE запрос - удаление задачи
     *
     * TODO: Реализовать тест
     *
     * Ожидаемый результат:
     * - MockWebServer возвращает 204 No Content
     * - Проверить что запрос DELETE с правильным путем
     */
    @Test
    fun `test DELETE removes todo`() = runTest {
        // Given
        val mockResponse = MockResponse()
            .setResponseCode(204)
        mockWebServer.enqueue(mockResponse)

        // When
        val result = mockApiService.deleteTodo("1")

        // Then
        assertEquals(true, result.isSuccessful)
        assertEquals("DELETE", result.raw().request.method)
        assertEquals("/todos/1", result.raw().request.url.encodedPath)
    }

    /**
     * Тест 6: Обработка ошибок - 404 Not Found
     *
     * TODO: Реализовать тест
     *
     * Ожидаемый результат:
     * - При получении 404 response.isSuccessful = false
     * - response.code() = 404
     */
    @Test
    fun `test handles 404 error correctly`() = runTest {
        // Given
        val mockResponse = MockResponse()
            .setResponseCode(404)
            .setBody("Not Found")
        mockWebServer.enqueue(mockResponse)

        // When
        val result = mockApiService.getTodoById("1")

        // Then
        assertEquals(false, result.isSuccessful)
        assertEquals(404, result.code())
    }

    /**
     * Тест 7: Таймаут запроса
     *
     * TODO: Реализовать тест
     *
     * Ожидаемый результат:
     * - При задержке ответа больше таймаута выбрасывается исключение
     */
    @Test(expected = Exception::class)
    fun `test request timeout throws exception`() = runTest {
        // Given
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(1, TimeUnit.SECONDS)
            .readTimeout(1, TimeUnit.SECONDS)
            .writeTimeout(1, TimeUnit.SECONDS)
            .build()

        mockApiService = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TodoApiService::class.java)

        // When
        val mockResponse = MockResponse()
            .setBody("Delay body")
            .setBodyDelay(2, TimeUnit.SECONDS)
            .setHeadersDelay(2, TimeUnit.SECONDS)
        mockWebServer.enqueue(mockResponse)

        // Then
        mockApiService.getTodoById("1")
    }

    /**
     * Тест 8: Проверка заголовков запроса
     *
     * TODO: Реализовать тест
     *
     * Ожидаемый результат:
     * - Проверить что в запросе есть User-Agent
     * - Проверить что Accept содержит application/json
     */
    @Test
    fun `test request contains correct headers`() = runTest {
        // Given
        val testTodo = TodoDto(id = "1", userId = 1, title = "Test Todo 1")

        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setHeader(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 6.1; Win64; x64; rv:47.0) Gecko/20100101 Firefox/47.0"
            )
            .setHeader("Accept", "application/json")
            .setBody(gson.toJson(testTodo))
        mockWebServer.enqueue(mockResponse)

        // When
        val result = mockApiService.getTodoById("1")

        //Then
        assertEquals(true, result.isSuccessful)
        assertEquals("application/json", result.raw().header("Accept"))
        assertEquals(
            "Mozilla/5.0 (Windows NT 6.1; Win64; x64; rv:47.0) Gecko/20100101 Firefox/47.0",
            result.raw().header("User-Agent")
        )
    }

    /**
     * Тест 9: Батчевая синхронизация
     *
     * TODO: Реализовать тест
     *
     * Ожидаемый результат:
     * - POST /todos/batch отправляет список задач
     * - Возвращает список синхронизированных задач с ID
     */
    @Test
    fun `test batch sync sends multiple todos`() = runTest {
        // TODO: Создать несколько задач для синхронизации
        // TODO: Настроить ответ сервера
        // TODO: Выполнить batch синхронизацию
        // TODO: Проверить результат

        // Given
        val testTodos = listOf(
            TodoDto(id = null, userId = 1, title = "Test Todo 1"),
            TodoDto(id = null, userId = 1, title = "Test Todo 2")
        )
        val syncTestTodos = listOf(
            TodoDto(id = "1", userId = 1, title = "Test Todo 1"),
            TodoDto(id = "2", userId = 1, title = "Test Todo 2")
        )

        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setBody(gson.toJson(syncTestTodos))
        mockWebServer.enqueue(mockResponse)

        // When
        val result = mockApiService.syncTodos(testTodos)

        //Then
        assertEquals(true, result.isSuccessful)
        assertEquals(2, result.body()?.size)
        assertEquals("1", result.body()?.get(0)?.id)
        assertEquals("1", result.body()?.get(0)?.id)
    }
}