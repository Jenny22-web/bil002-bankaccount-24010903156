package tr.edu.sakarya.bil002.tdd;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * TDD: GET /api/accounts/{no}/summary — toplam yatırılan, toplam çekilen ve işlem sayısı.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HesapOzetiTddTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    @Test
    void ozet_yatirmaVeCekmeler_dogruToplamlar() throws Exception {
        String no = accountService.createAccount("Ozet Test", "STANDARD", 1000.0).getAccountNumber();
        accountService.deposit(no, 500.0);
        accountService.deposit(no, 250.0);
        accountService.withdraw(no, 300.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(750.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(300.0))
                .andExpect(jsonPath("$.transactionCount").value(3));
    }

    @Test
    void ozet_islemYok_sifirlar() throws Exception {
        String no = accountService.createAccount("Ozet Test", "STANDARD", 0.0).getAccountNumber();

        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(0));
    }

    @Test
    void ozet_olmayanHesap_404() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}/summary", "0000000000"))
                .andExpect(status().isNotFound());
    }
}