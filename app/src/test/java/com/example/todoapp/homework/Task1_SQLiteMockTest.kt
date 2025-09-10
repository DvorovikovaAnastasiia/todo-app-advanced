package com.example.todoapp.homework

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.todoapp.data.database.TodoDatabase
import com.example.todoapp.data.database.dao.TodoDao
import com.example.todoapp.data.database.entity.TodoEntity
import com.example.todoapp.data.database.entity.Priority
import com.example.todoapp.data.database.entity.SyncStatus
import com.example.todoapp.data.api.TodoApiService
import com.example.todoapp.data.network.NetworkManager
import com.example.todoapp.data.repository.CachedTodoRepository
import com.example.todoapp.core.idling.IdlingResourceProvider
import com.example.todoapp.data.database.entity.SyncStatus.LOCAL
import com.example.todoapp.data.database.entity.SyncStatus.SYNCED
import com.example.todoapp.domain.model.Todo
import com.example.todoapp.domain.model.TodoPriority
import com.example.todoapp.domain.model.TodoSyncStatus
import com.example.todoapp.domain.model.TodoSyncStatus.PENDING
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.Ignore
import org.junit.runner.RunWith
import java.util.Date

/**
 * Домашнее задание - Часть 1: Тестирование SQLite с in-memory базой данных
 *
 * Цель: Научиться тестировать работу со списком задач используя in-memory Room DB
 * для быстрых и изолированных тестов без файловой системы.
 *
 * ВАЖНО: В этом задании используется настоящая in-memory база данных Room,
 * что позволяет тестировать реальную логику работы с БД без использования файлов.
 */
@RunWith(AndroidJUnit4::class)
class Task1_SQLiteMockTest {

    private lateinit var database: TodoDatabase
    private lateinit var todoDao: TodoDao
    private lateinit var mockApiService: TodoApiService
    private lateinit var mockNetworkManager: NetworkManager
    private lateinit var mockIdlingResource: IdlingResourceProvider
    private lateinit var repository: CachedTodoRepository
    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TodoDatabase::class.java).build()
        todoDao = database.todoDao()
        mockApiService = mockk(relaxed = true)
        mockNetworkManager = mockk()
        mockIdlingResource = mockk(relaxed = true)
        repository =
            CachedTodoRepository(todoDao, mockApiService, mockNetworkManager, mockIdlingResource)
    }

    @After
    fun tearDown() {
        database.close()
    }

    /**
     * Тест 1: Получение всех задач из in-memory БД
     *
     * Ожидаемый результат:
     * - Вставить 3 задачи в реальную in-memory БД через DAO
     * - Вызвать repository.getAllTodos()
     * - Проверить что все 3 задачи присутствуют в результате
     * - Проверить корректность преобразования Entity в Domain модели
     */
    @Test
    fun `test getAllTodos returns all tasks from database`() = runTest {
        //Given
        todoDao.insertTodo(TodoEntity(title = "Todo 1"))
        todoDao.insertTodo(TodoEntity(title = "Todo 2"))
        todoDao.insertTodo(TodoEntity(title = "Todo 3"))

        //When
        repository.getAllTodos()

        // Then
        val remainingTodos = todoDao.getAllTodos().first()
        assertEquals(3, remainingTodos.size)
    }

    /**
     * Тест 2: Создание новой задачи без интернета
     *
     * Ожидаемый результат:
     * - При отсутствии сети задача сохраняется локально
     * - Статус синхронизации = PENDING
     * - API не вызывается
     */
    @Test
    fun `test insertTodo saves locally when no network`() = runTest {
        // Given
        every { mockNetworkManager.isNetworkAvailable() } returns false

        // When
        repository.insertTodo(Todo(id = 0, title = "Offline ToDo"))

        // Then
        val localTodos = repository.getAllTodos().first()
        assertEquals(1, localTodos.size)
        assertEquals(PENDING, localTodos[0].syncStatus)

        coVerify(inverse = true) { mockApiService.createTodo(any()) }
    }

    /**
     * Тест 3: Поиск задач по ключевому слову
     *
     * Ожидаемый результат:
     * - Mock DAO возвращает задачи содержащие поисковый запрос
     * - Поиск регистронезависимый
     * - Возвращаются только подходящие задачи
     */
    @Test
    fun `test searchTodos returns filtered tasks`() = runTest {
        // Given
        todoDao.insertTodo(TodoEntity(title = "Todo should be Found"))
        todoDao.insertTodo(TodoEntity(title = "Todo should not be Found"))

        // When
        val foundTodos = repository.searchTodos("should be found").first()

        // Then
        assertEquals(1, foundTodos.size)
        assertEquals("Todo should be Found", foundTodos[0].title)
    }

    /**
     * Тест 4: Обновление статуса задачи (выполнено/не выполнено)
     *
     * Ожидаемый результат:
     * - При вызове toggleCompletion статус меняется
     * - Обновляется время изменения
     * - Статус синхронизации меняется на PENDING
     */
    @Test
    fun `test toggleCompletion changes task status`() = runTest {
        // Given
        every { mockNetworkManager.isNetworkAvailable() } returns true
        val todoToChangeStatus = TodoEntity(id = 1, title = "Todo to complete")
        todoDao.insertTodo(todoToChangeStatus)

        // When
        repository.toggleCompletion(todoToChangeStatus.id)
        val todos = repository.getAllTodos().first()

        //Then
        assertEquals(1, todos.size)
        assertEquals(true, todos[0].isCompleted)
        assertNotEquals(todoToChangeStatus.updatedAt, todos[0].updatedAt)
    }

    /**
     * Тест 5: Получение статистики (количество активных/выполненных задач)
     *
     * Ожидаемый результат:
     * - getActiveCount возвращает правильное количество активных задач
     * - getCompletedCount возвращает правильное количество выполненных задач
     */
    @Test
    fun `test getStatistics returns correct counts`() = runTest {
        // Given
        todoDao.insertTodos(
            listOf(
                TodoEntity(id = 1, title = "Todo 1", isCompleted = false),
                TodoEntity(id = 2, title = "Todo 2", isCompleted = true),
                TodoEntity(id = 3, title = "Todo 3", isCompleted = true)
            )
        )

        // When
        val activeTodos = repository.getActiveCount().first()
        val completedTodos = repository.getCompletedCount().first()

        // Then
        assertEquals(1, activeTodos)
        assertEquals(2, completedTodos)
    }

    /**
     * Тест 6: Удаление выполненных задач
     *
     * Ожидаемый результат:
     * - deleteCompletedTodos удаляет только выполненные задачи
     * - Активные задачи остаются в БД
     */
    @Test
    fun `test deleteCompletedTodos removes only completed tasks`() = runTest {
        // Given
        todoDao.insertTodos(
            listOf(
                TodoEntity(id = 1, title = "Todo 1", isCompleted = false),
                TodoEntity(id = 2, title = "Todo 2", isCompleted = false),
                TodoEntity(id = 3, title = "Todo 3", isCompleted = true)
            )
        )

        // When
        repository.deleteCompletedTodos()
        val todos = repository.getAllTodos().first()

        // Then
        assertEquals(2, todos.size)
    }

    /**
     * Тест 7: Фильтрация по приоритету
     *
     * Ожидаемый результат:
     * - getTodosByPriority возвращает только задачи с указанным приоритетом
     */
    @Test
    fun `test getTodosByPriority returns filtered tasks`() = runTest {
        // Given
        todoDao.insertTodos(
            listOf(
                TodoEntity(id = 1, title = "Todo 1", priority = Priority.HIGH),
                TodoEntity(id = 2, title = "Todo 2", priority = Priority.NORMAL),
                TodoEntity(id = 3, title = "Todo 3", priority = Priority.LOW),
                TodoEntity(id = 4, title = "Todo 4", priority = Priority.URGENT)
            )
        )

        // When
        val urgentTodos = repository.getTodosByPriority(TodoPriority.URGENT).first()

        // Then
        assertEquals(1, urgentTodos.size)
    }
}