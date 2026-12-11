package com.example.pr_8

import android.util.Log
import androidx.room.withTransaction
import com.example.pr_8.data.AppDatabase
import com.example.pr_8.data.Cuisine
import com.example.pr_8.data.Recipe
import com.example.pr_8.data.RecipeType
import kotlinx.coroutines.flow.first
import kotlin.system.measureTimeMillis

class Console(private val db: AppDatabase) {
    private val cuisineDao = db.cuisineDao()
    private val recipeDao = db.recipeDao()

    suspend fun run(script: List<String>) {
        Log.d(TAG, "=== Начало проверки Room, вариант 11 ===")
        for (line in script) {
            Log.d(TAG, "> $line")
            try {
                execute(line)
            } catch (e: Exception) {
                Log.e(TAG, "Ошибка: ${e.message}")
            }
        }
        Log.d(TAG, "=== Проверка завершена ===")
    }

    private suspend fun execute(line: String) {
        val parts = tokenize(line)
        require(parts.isNotEmpty()) { "Пустая команда" }

        when (parts[0]) {
            "addcuisine" -> {
                requireArgs(parts, 2, "addcuisine \"название\"")
                addCuisine(parts[1])
            }

            "listcuisines" -> {
                cuisineDao.getAll().forEach { Log.d(TAG, it.toString()) }
            }

            "add" -> {
                requireArgs(parts, 6, "add cuisineId \"название\" минуты калории тип")
                val recipe = createRecipe(
                    cuisineId = parts[1].asLong("cuisineId"),
                    title = parts[2],
                    minutes = parts[3].asInt("минуты"),
                    calories = parts[4].asInt("калории"),
                    type = parts[5]
                )
                val id = recipeDao.insert(recipe)
                Log.d(TAG, "Добавлен рецепт с id=$id")
            }

            "addmany" -> {
                requireArgs(parts, 3, "addmany cuisineId \"название|минуты|калории|тип;...\"")
                val cuisineId = parts[1].asLong("cuisineId")
                val recipes = parts[2].split(";").map { item ->
                    val fields = item.split("|")
                    require(fields.size == 4) {
                        "Неверная запись '$item'. Формат: название|минуты|калории|тип"
                    }
                    createRecipe(
                        cuisineId = cuisineId,
                        title = fields[0],
                        minutes = fields[1].asInt("минуты"),
                        calories = fields[2].asInt("калории"),
                        type = fields[3]
                    )
                }
                db.withTransaction {
                    recipeDao.insertAll(recipes)
                }
                Log.d(TAG, "В транзакции добавлено записей: ${recipes.size}")
            }

            "update" -> {
                requireArgs(parts, 7, "update id cuisineId \"название\" минуты калории тип")
                val id = parts[1].asLong("id")
                val oldRecipe = recipeDao.getById(id)
                    ?: throw IllegalArgumentException("Рецепт с id=$id не найден")
                val changed = createRecipe(
                    cuisineId = parts[2].asLong("cuisineId"),
                    title = parts[3],
                    minutes = parts[4].asInt("минуты"),
                    calories = parts[5].asInt("калории"),
                    type = parts[6]
                )
                recipeDao.update(changed.copy(id = oldRecipe.id))
                Log.d(TAG, "Обновлён рецепт с id=$id")
            }

            "delete" -> {
                requireArgs(parts, 2, "delete id")
                val id = parts[1].asLong("id")
                val recipe = recipeDao.getById(id)
                    ?: throw IllegalArgumentException("Рецепт с id=$id не найден")
                recipeDao.delete(recipe)
                Log.d(TAG, "Удалён рецепт с id=$id")
            }

            "list" -> {
                require(parts.size <= 2) { "Формат: list [cuisineId]" }
                val cuisineId = parts.getOrNull(1)?.asLong("cuisineId")
                val rows = recipeDao.getAll()
                    .filter { cuisineId == null || it.cuisineId == cuisineId }
                    .sortedBy { it.title }
                    .map {
                        "id=${it.id}, кухня=${it.cuisineId}, ${it.title}, " +
                            "${it.minutes} мин, ${it.calories} ккал, ${it.type}"
                    }
                if (rows.isEmpty()) Log.d(TAG, "Список пуст")
                rows.forEach { Log.d(TAG, it) }
            }

            "find" -> {
                requireArgs(parts, 2, "find \"часть названия\"")
                findBothWays(parts[1])
            }

            "fast" -> {
                requireArgs(parts, 2, "fast максимальное_время")
                val maxMinutes = parts[1].asInt("максимальное время")
                val recipes = recipeDao.findFasterThan(maxMinutes)
                Log.d(TAG, "Рецепты быстрее $maxMinutes мин: ${recipes.size}")
                recipes.forEach { Log.d(TAG, it.toString()) }
            }

            "stat" -> {
                val count = recipeDao.count()
                val average = recipeDao.averageCalories()
                Log.d(TAG, "Всего рецептов: $count")
                Log.d(TAG, "Средняя калорийность: %.2f ккал".format(average))
            }

            "join" -> {
                val rows = recipeDao.getRecipesWithCuisine()
                if (rows.isEmpty()) Log.d(TAG, "Список пуст")
                rows.forEach {
                    Log.d(
                        TAG,
                        "${it.title} — ${it.cuisineTitle}, ${it.minutes} мин, " +
                            "${it.calories} ккал, ${it.type}"
                    )
                }
            }

            "flow" -> {
                requireArgs(parts, 2, "flow cuisineId")
                val cuisineId = parts[1].asLong("cuisineId")
                requireCuisine(cuisineId)
                val recipes = recipeDao.observeByCuisine(cuisineId).first()
                Log.d(TAG, "Flow выдал ${recipes.size} рецептов для кухни id=$cuisineId")
                recipes.forEach { Log.d(TAG, it.toString()) }
            }

            "benchmark" -> addBenchmarkRecipes()

            "help" -> Log.d(TAG, HELP)

            else -> Log.d(TAG, "Неизвестная команда: ${parts[0]}")
        }
    }

    private suspend fun addCuisine(title: String) {
        require(title.isNotBlank()) { "Название кухни не должно быть пустым" }
        val existing = cuisineDao.getAll().firstOrNull { it.title.equals(title, true) }
        if (existing != null) {
            Log.d(TAG, "Кухня уже существует: $existing")
            return
        }
        val id = cuisineDao.insert(Cuisine(title = title.trim()))
        Log.d(TAG, "Добавлена кухня с id=$id")
    }

    private suspend fun createRecipe(
        cuisineId: Long,
        title: String,
        minutes: Int,
        calories: Int,
        type: String
    ): Recipe {
        requireCuisine(cuisineId)
        require(title.isNotBlank()) { "Название рецепта не должно быть пустым" }
        require(minutes > 0) { "Время приготовления должно быть больше нуля" }
        require(calories >= 0) { "Калорийность не может быть отрицательной" }
        val recipeType = runCatching { RecipeType.valueOf(type.uppercase()) }.getOrElse {
            throw IllegalArgumentException(
                "Неизвестный тип '$type'. Доступно: ${RecipeType.entries.joinToString()}"
            )
        }
        return Recipe(
            cuisineId = cuisineId,
            title = title.trim(),
            minutes = minutes,
            calories = calories,
            type = recipeType
        )
    }

    private suspend fun requireCuisine(id: Long): Cuisine {
        return cuisineDao.getById(id)
            ?: throw IllegalArgumentException("Кухня с id=$id не найдена")
    }

    private suspend fun findBothWays(query: String) {
        require(query.isNotBlank()) { "Условие поиска не должно быть пустым" }

        val inMemory: List<Recipe>
        val memoryTime = measureTimeMillis {
            inMemory = recipeDao.getAll().filter {
                it.title.contains(query, ignoreCase = true)
            }
        }

        val fromDatabase: List<Recipe>
        val databaseTime = measureTimeMillis {
            fromDatabase = recipeDao.findByTitle(query)
        }

        Log.d(TAG, "find '$query': getAll().filter — ${inMemory.size} записей, $memoryTime мс")
        Log.d(TAG, "find '$query': @Query — ${fromDatabase.size} записей, $databaseTime мс")
        val conclusion = when {
            databaseTime < memoryTime -> "@Query быстрее в данном запуске"
            databaseTime > memoryTime -> "getAll().filter быстрее в данном запуске"
            else -> "оба способа показали одинаковое время в данном запуске"
        }
        Log.d(TAG, "Вывод по замеру: $conclusion")
        fromDatabase.take(20).forEach { Log.d(TAG, it.toString()) }
        if (fromDatabase.size > 20) {
            Log.d(TAG, "Показаны первые 20 результатов из ${fromDatabase.size}")
        }
    }

    private suspend fun addBenchmarkRecipes() {
        if (recipeDao.count() >= 1000) {
            Log.d(TAG, "В базе уже не менее 1000 записей, повторное добавление не требуется")
            return
        }
        val cuisineId = cuisineDao.getAll().firstOrNull()?.id
            ?: throw IllegalArgumentException("Сначала добавьте хотя бы одну кухню")
        val recipes = List(1000) { index ->
            val number = index + 1
            Recipe(
                cuisineId = cuisineId,
                title = if (number % 10 == 0) {
                    "Паста тестовая $number"
                } else {
                    "Тестовый рецепт $number"
                },
                minutes = 10 + number % 80,
                calories = 150 + number % 600,
                type = RecipeType.entries[index % RecipeType.entries.size]
            )
        }
        val elapsed = measureTimeMillis {
            db.withTransaction {
                recipeDao.insertAll(recipes)
            }
        }
        Log.d(TAG, "Для замера добавлено 1000 записей за $elapsed мс")
    }

    private fun tokenize(line: String): List<String> {
        return TOKEN_REGEX.findAll(line.trim()).map { match ->
            match.groups[1]?.value ?: match.groups[2]!!.value
        }.toList()
    }

    private fun requireArgs(parts: List<String>, count: Int, format: String) {
        require(parts.size == count) { "Формат: $format" }
    }

    private fun String.asLong(name: String): Long {
        return toLongOrNull() ?: throw IllegalArgumentException("'$this' — неверный $name")
    }

    private fun String.asInt(name: String): Int {
        return toIntOrNull() ?: throw IllegalArgumentException("'$this' — неверное поле $name")
    }

    companion object {
        private const val TAG = "ROOM_LAB"
        private val TOKEN_REGEX = Regex("\"([^\"]*)\"|(\\S+)")

        private const val HELP = """
            addcuisine "название"
            listcuisines
            add cuisineId "название" минуты калории тип
            addmany cuisineId "название|минуты|калории|тип;..."
            update id cuisineId "название" минуты калории тип
            delete id
            list [cuisineId]
            find "часть названия"
            fast максимальное_время
            stat
            join
            flow cuisineId
            benchmark
        """

        val verificationScript = listOf(
            "addcuisine \"Итальянская\"",
            "addcuisine \"Русская\"",
            "addcuisine \"Азиатская\"",
            "addcuisine \"\"",
            "listcuisines",
            "add 1 \"Паста Карбонара\" 25 550 DINNER",
            "add 1 \"Пицца Маргарита\" 30 700 DINNER",
            "add 2 \"Борщ\" 60 320 LUNCH",
            "add 2 \"Сырники\" 20 410 BREAKFAST",
            "add 3 \"Вок с курицей\" 35 480 DINNER",
            "add 1 \"\" 20 300 DINNER",
            "addmany 1 \"Ризотто|20|450|DINNER;Лазанья|45|620|DINNER\"",
            "list",
            "list 2",
            "find \"Паста\"",
            "fast 30",
            "stat",
            "join",
            "flow 1",
            "update 1 1 \"Паста Карбонара обновлённая\" 22 530 DINNER",
            "update 999999 1 \"Несуществующий рецепт\" 20 300 DINNER",
            "delete 4",
            "delete 999999",
            "list 1",
            "benchmark",
            "find \"Паста\"",
            "stat"
        )
    }
}
