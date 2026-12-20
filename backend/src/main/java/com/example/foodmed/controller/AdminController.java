package com.example.foodmed.controller;

import com.example.foodmed.dto.AdminDtos.*;
import com.example.foodmed.dto.PageResult;
import com.example.foodmed.service.AdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping("/overview")
    public Overview overview() {
        return admin.overview();
    }

    @GetMapping("/users")
    public PageResult<RegisteredUser> users(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return admin.users(page, size);
    }

    @GetMapping("/terms")
    public PageResult<Term> terms(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size) {
        return admin.terms(page, size);
    }

    @PostMapping("/terms")
    @ResponseStatus(HttpStatus.CREATED)
    public Term create(@Valid @RequestBody TermInput input) {
        return admin.saveTerm(null, input);
    }

    @PutMapping("/terms/{id}")
    public Term update(@PathVariable @Positive long id, @Valid @RequestBody TermInput input) {
        return admin.saveTerm(id, input);
    }

    @DeleteMapping("/terms/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive long id) {
        admin.deleteTerm(id);
    }
}
