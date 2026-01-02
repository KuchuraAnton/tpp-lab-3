package com.example.lab3_clean;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Controller
public class SqlController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/")
    public String home(Model model) {
        return "main";
    }

    @PostMapping("/execute")
    public String executeCommand(@RequestParam("command") String command, Model model) {
        String cmd = command.trim();
        String lowerCmd = cmd.toLowerCase().replaceAll("\\s+", " ");

        try {
            // 1. SELECT
            if (lowerCmd.startsWith("select")) {
                List<Map<String, Object>> result = jdbcTemplate.queryForList(cmd);
                model.addAttribute("result", result);
                model.addAttribute("successMessage", "Знайдено записів: " + result.size());
            }
            // 2. INSERT (Парсинг для захисту від SQL Injection)
            // Формат: insert demography (region='...', oblast='...', settlement='...')
            else if (lowerCmd.startsWith("insert demography")) {
                handleInsert(cmd, model);
            }
            // 3. DELETE (Парсинг для захисту від SQL Injection)
            // Формат: delete demography (id='...')
            else if (lowerCmd.startsWith("delete demography")) {
                handleDelete(cmd, model);
            }
            else {
                model.addAttribute("error", "Невідома команда або неправильний формат.");
            }
        } catch (Exception e) {
            model.addAttribute("error", "SQL Помилка: " + e.getMessage());
        }

        model.addAttribute("lastCommand", command);
        return "main";
    }

    private void handleInsert(String command, Model model) {
        String region = extractValue(command, "region");
        String oblast = extractValue(command, "oblast");
        String settlement = extractValue(command, "settlement");

        if (region != null && oblast != null && settlement != null) {
            // Використовуємо параметри (?) - захист від ін'єкцій
            jdbcTemplate.update("INSERT INTO demography (region, oblast, settlement) VALUES (?, ?, ?)",
                    region, oblast, settlement);
            model.addAttribute("successMessage", "Успішно додано: " + settlement);
        } else {
            model.addAttribute("error", "Помилка формату! Приклад: insert demography (region='North', oblast='Sumy', settlement='Sumy')");
        }
    }

    private void handleDelete(String command, Model model) {
        String idStr = extractValue(command, "id");
        if (idStr != null) {
            try {
                int rows = jdbcTemplate.update("DELETE FROM demography WHERE id = ?", Integer.parseInt(idStr));
                model.addAttribute("successMessage", "Видалено записів: " + rows);
            } catch (NumberFormatException e) {
                model.addAttribute("error", "ID має бути числом!");
            }
        } else {
            model.addAttribute("error", "ID не знайдено. Приклад: delete demography (id='1')");
        }
    }

    private String extractValue(String text, String key) {
        Pattern pattern = Pattern.compile(key + "\\s*=\\s*'([^']*)'", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }
}