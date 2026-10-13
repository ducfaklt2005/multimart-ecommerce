package com.multimart.web.store;

import com.multimart.dto.RegisterForm;
import com.multimart.exception.BusinessException;
import com.multimart.model.User;
import com.multimart.security.CustomUserDetails;
import com.multimart.security.SecurityUtils;
import com.multimart.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final SecurityContextRepository securityContextRepository;

    @GetMapping("/login")
    public String login() {
        if (SecurityUtils.isAuthenticated()) return "redirect:/";
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        if (SecurityUtils.isAuthenticated()) return "redirect:/";
        model.addAttribute("form", new RegisterForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult binding,
                           HttpServletRequest request, HttpServletResponse response, RedirectAttributes ra) {
        if (!binding.hasErrors() && userService.emailExists(form.getEmail())) {
            binding.rejectValue("email", "exists", "Email đã được sử dụng");
        }
        if (binding.hasErrors()) return "auth/register";
        User user;
        try {
            user = userService.register(form);
        } catch (BusinessException e) {
            binding.rejectValue("email", "exists", e.getMessage());
            return "auth/register";
        }
        // Tự động đăng nhập sau khi đăng ký
        CustomUserDetails details = new CustomUserDetails(user);
        var auth = new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        ra.addFlashAttribute("success", "Chào mừng " + user.getFullName() + "! Tài khoản của bạn đã được tạo.");
        return "redirect:/";
    }
}
