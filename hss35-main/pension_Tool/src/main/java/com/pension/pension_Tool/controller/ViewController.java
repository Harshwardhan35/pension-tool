//ViewController redirects the root URL ("/") to the login page of the pension tool.
package com.pension.pension_Tool.controller;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ViewController {

     //Redirect root path ("/") to login page
    @GetMapping("/")
    public String redirectToLogin() {
        return "redirect:/login.html";
    }
}
