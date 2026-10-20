package com.multimart.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Kiểm thử phân quyền: trang công khai, trang cần đăng nhập, khu vực admin/seller.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAccessTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void publicPagesAreAccessibleWithoutLogin() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/products")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
    }

    @Test
    void protectedPagesRedirectAnonymousToLogin() throws Exception {
        mockMvc.perform(get("/cart")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mockMvc.perform(get("/orders")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/admin")).andExpect(status().is3xxRedirection());
    }

    @Test
    void customerCannotAccessAdminOrSellerArea() throws Exception {
        mockMvc.perform(get("/admin").with(user("customer").roles("CUSTOMER"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/seller/dashboard").with(user("customer").roles("CUSTOMER"))).andExpect(status().isForbidden());
    }

    @Test
    void adminCanOpenDashboard() throws Exception {
        mockMvc.perform(get("/admin").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/settings").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void sellerWithoutApprovedShopIsRedirectedToRegistration() throws Exception {
        mockMvc.perform(get("/seller/products").with(user("seller").roles("SELLER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/seller/register"));
    }
}
