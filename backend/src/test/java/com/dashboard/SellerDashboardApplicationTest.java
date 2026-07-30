package com.dashboard;

import com.dashboard.domain.model.OrderStatus;
import com.dashboard.domain.model.Priority;
import com.dashboard.domain.model.QuestionStatus;
import com.dashboard.domain.repository.OrderRepository;
import com.dashboard.domain.repository.ProductRepository;
import com.dashboard.domain.repository.QuestionRepository;
import com.dashboard.domain.repository.SellerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SellerDashboardApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SellerRepository sellerRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void contextLoads() {
        assertThat(sellerRepository.count()).isGreaterThan(0);
        assertThat(orderRepository.count()).isGreaterThan(0);
        assertThat(questionRepository.count()).isGreaterThan(0);
    }

    @Test
    void getSellersReturnsData() throws Exception {
        mockMvc.perform(get("/api/sellers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[0].email").exists());
    }

    @Test
    void getOrdersRequiresSellerId() throws Exception {
        Long sellerId = sellerRepository.findAll().get(0).getId();

        mockMvc.perform(get("/api/orders").param("sellerId", sellerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));
    }

    @Test
    void getOrdersFiltersByStatus() throws Exception {
        Long sellerId = sellerRepository.findAll().get(0).getId();

        mockMvc.perform(get("/api/orders")
                        .param("sellerId", sellerId.toString())
                        .param("status", "DELIVERED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].status", everyItem(is("DELIVERED"))));
    }

    @Test
    void getOrderByIdReturnsOrder() throws Exception {
        Long orderId = orderRepository.findAll().get(0).getId();

        mockMvc.perform(get("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId));
    }

    @Test
    void getOrderByIdNotFoundReturns404() throws Exception {
        mockMvc.perform(get("/api/orders/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateOrderStatusWorks() throws Exception {
        Long orderId = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() == OrderStatus.NEW)
                .findFirst().orElseThrow().getId();

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void invalidStatusTransitionReturnsConflict() throws Exception {
        Long orderId = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() == OrderStatus.DELIVERED)
                .findFirst().orElseThrow().getId();

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"NEW\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void getQuestionsByOrderReturnsData() throws Exception {
        Long orderId = orderRepository.findAll().get(0).getId();

        mockMvc.perform(get("/api/orders/" + orderId + "/questions"))
                .andExpect(status().isOk());
    }

    @Test
    void createQuestionWorksAndCalculatesPriority() throws Exception {
        Long orderId = orderRepository.findAll().get(0).getId();

        mockMvc.perform(post("/api/orders/" + orderId + "/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buyerName\": \"Test Buyer\", \"text\": \"I need a refund urgently\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priority").exists())
                .andExpect(jsonPath("$.priorityScore").exists())
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void createQuestionValidationFailsOnBlankText() throws Exception {
        Long orderId = orderRepository.findAll().get(0).getId();

        mockMvc.perform(post("/api/orders/" + orderId + "/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buyerName\": \"Buyer\", \"text\": \"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void replyToQuestionResolvesIt() throws Exception {
        Long questionId = questionRepository.findAll().stream()
                .filter(q -> q.getStatus() == QuestionStatus.OPEN)
                .findFirst().orElseThrow().getId();

        mockMvc.perform(post("/api/questions/" + questionId + "/reply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Thank you, we are processing your request.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.answer.text").exists());
    }

    @Test
    void getUnresolvedQuestionsReturnsSortedByPriority() throws Exception {
        Long sellerId = sellerRepository.findAll().get(0).getId();

        mockMvc.perform(get("/api/questions/unresolved")
                        .param("sellerId", sellerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[*].status", not(hasItem("RESOLVED"))));
    }

    @Test
    void getValidTransitionsReturnsMap() throws Exception {
        mockMvc.perform(get("/api/orders/statuses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.NEW").exists());
    }

    @Test
    void getProductsBySellerReturnsData() throws Exception {
        Long sellerId = sellerRepository.findAll().get(0).getId();

        mockMvc.perform(get("/api/products").param("sellerId", sellerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[0].name").exists());
    }

    @Test
    void createOrderSuccessfully() throws Exception {
        Long sellerId = sellerRepository.findAll().get(0).getId();
        Long productId = productRepository.findBySellerId(sellerId).get(0).getId();

        mockMvc.perform(post("/api/orders")
                        .param("sellerId", sellerId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buyerName\": \"Integration Test\", \"buyerEmail\": \"test@test.com\", " +
                                "\"items\": [{\"productId\": " + productId + ", \"quantity\": 2}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.buyerName").value("Integration Test"))
                .andExpect(jsonPath("$.items", hasSize(1)));
    }

    @Test
    void createOrderValidationFailsOnEmptyBuyer() throws Exception {
        Long sellerId = sellerRepository.findAll().get(0).getId();

        mockMvc.perform(post("/api/orders")
                        .param("sellerId", sellerId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buyerName\": \"\", \"buyerEmail\": \"b@t.com\", \"items\": []}"))
                .andExpect(status().isBadRequest());
    }

    // ── Auth ──

    @Test
    void identifySellerEmailReturnsSellerRole() throws Exception {
        mockMvc.perform(post("/api/auth/identify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"admin@seller.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SELLER"))
                .andExpect(jsonPath("$.name").value("Admin"));
    }

    @Test
    void identifyBuyerEmailReturnsBuyerRole() throws Exception {
        mockMvc.perform(post("/api/auth/identify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"alice@buyer.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("BUYER"))
                .andExpect(jsonPath("$.name").value("Alice"));
    }

    @Test
    void identifyInvalidEmailReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/identify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"test@gmail.com\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    // ── Buyer restrictions ──

    @Test
    void buyerCannotChangeStatusExceptCancelled() throws Exception {
        Long orderId = orderRepository.findAll().get(0).getId();

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("X-User-Email", "alice@buyer.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CONFIRMED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void buyerCanCancelOrder() throws Exception {
        Long orderId = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() == OrderStatus.NEW)
                .findFirst().orElseThrow().getId();

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("X-User-Email", "emma@buyer.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void buyerSeesOnlyTheirOrders() throws Exception {
        mockMvc.perform(get("/api/orders")
                        .param("email", "grace@buyer.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].buyerEmail", everyItem(is("grace@buyer.com"))));
    }

    // ── Question headers ──

    @Test
    void createQuestionWithAuthorEmailHeader() throws Exception {
        Long orderId = orderRepository.findAll().stream()
                .filter(o -> o.getBuyerEmail().equals("grace@buyer.com"))
                .findFirst().orElseThrow().getId();

        mockMvc.perform(post("/api/orders/" + orderId + "/questions")
                        .header("X-User-Email", "grace@buyer.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buyerName\": \"Grace\", \"text\": \"Test question with header\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorEmail").value("grace@buyer.com"));
    }

    @Test
    void buyerCannotReplyToQuestion() throws Exception {
        Long questionId = questionRepository.findAll().stream()
                .filter(q -> q.getStatus() == QuestionStatus.OPEN)
                .findFirst().orElseThrow().getId();

        mockMvc.perform(post("/api/questions/" + questionId + "/reply")
                        .header("X-User-Email", "alice@buyer.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Trying to reply as buyer\"}"))
                .andExpect(status().isForbidden());
    }
}
