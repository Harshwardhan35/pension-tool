package com.pension.pension_Tool.controller;

import com.pension.pension_Tool.entity.Employer;
import com.pension.pension_Tool.repository.EmployerRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/public/employers")
@CrossOrigin
public class EmployerController {
    private final EmployerRepository repo;
    public EmployerController(EmployerRepository repo) { this.repo = repo; }

    @GetMapping
    public List<Employer> all() {
        return repo.findAll();
    }
}
