package com.supporthub.web;

import com.supporthub.user.RegistrationForm;
import com.supporthub.user.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/register")
public class RegistrationController {

    private final UserService users;

    public RegistrationController(UserService users) {
        this.users = users;
    }

    @GetMapping
    public String form(Model model) {
        model.addAttribute("form", RegistrationForm.blank());
        return "register";
    }

    @PostMapping
    public String register(@Valid @ModelAttribute("form") RegistrationForm form,
                           BindingResult errors,
                           RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return "register";
        }
        try {
            users.registerCustomer(form);
        } catch (UserService.EmailAlreadyRegisteredException e) {
            errors.rejectValue("email", "duplicate", "That email is already registered");
            return "register";
        }
        redirect.addFlashAttribute("message", "Account created. Please sign in.");
        return "redirect:/login";
    }
}
