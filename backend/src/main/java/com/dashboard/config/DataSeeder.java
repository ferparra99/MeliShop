package com.dashboard.config;

import com.dashboard.domain.model.*;
import com.dashboard.domain.repository.*;
import com.dashboard.domain.service.PriorityCalculator;
import com.dashboard.infrastructure.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements ApplicationRunner {

    private final SellerRepository sellerRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final QuestionRepository questionRepository;
    private final PriorityCalculator priorityCalculator;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (sellerRepository.count() > 0) return;

        log.info("Seeding database with demo data...");

        Seller seller = sellerRepository.save(Seller.builder()
                .name("Tech Store")
                .email("admin@seller.com")
                .phoneNumber("+573192742662")
                .build());

        Product laptop = productRepository.save(Product.builder()
                .name("ProBook Laptop 15\"")
                .description("Intel i7, 16GB RAM, 512GB SSD")
                .basePrice(new BigDecimal("1299.99"))
                .category("Computers")
                .seller(seller)
                .build());

        Product headphones = productRepository.save(Product.builder()
                .name("NoiseCancelling Headphones X200")
                .description("Wireless, 30h battery, ANC")
                .basePrice(new BigDecimal("249.99"))
                .category("Audio")
                .seller(seller)
                .build());

        Product phone = productRepository.save(Product.builder()
                .name("SmartPhone Z9 Pro")
                .description("6.7\" OLED, 256GB, 5G")
                .basePrice(new BigDecimal("899.99"))
                .category("Phones")
                .seller(seller)
                .build());

        Product tablet = productRepository.save(Product.builder()
                .name("TabPad 10.5\"")
                .description("2K display, 128GB, Stylus included")
                .basePrice(new BigDecimal("499.99"))
                .category("Tablets")
                .seller(seller)
                .build());

        Product charger = productRepository.save(Product.builder()
                .name("FastCharge 65W USB-C")
                .description("Universal fast charger, 3 ports")
                .basePrice(new BigDecimal("49.99"))
                .category("Accessories")
                .seller(seller)
                .build());

        // --- ORDERS ---

        Order order1 = createOrder(seller, "Alice Johnson", "alice@buyer.com",
                OrderStatus.DELIVERED, LocalDateTime.now().minusDays(15));
        order1.getItems().add(OrderItem.builder()
                .order(order1).product(laptop).quantity(1).unitPrice(new BigDecimal("1299.99")).build());
        order1.getItems().add(OrderItem.builder()
                .order(order1).product(charger).quantity(2).unitPrice(new BigDecimal("49.99")).build());
        orderRepository.save(order1);

        Order order2 = createOrder(seller, "Bob Martinez", "bob@buyer.com",
                OrderStatus.SHIPPED, LocalDateTime.now().minusDays(5));
        order2.getItems().add(OrderItem.builder()
                .order(order2).product(phone).quantity(1).unitPrice(new BigDecimal("899.99")).build());
        order2.getItems().add(OrderItem.builder()
                .order(order2).product(headphones).quantity(1).unitPrice(new BigDecimal("249.99")).build());
        orderRepository.save(order2);

        Order order3 = createOrder(seller, "Carol White", "carol@buyer.com",
                OrderStatus.PROCESSING, LocalDateTime.now().minusDays(3));
        order3.getItems().add(OrderItem.builder()
                .order(order3).product(tablet).quantity(1).unitPrice(new BigDecimal("499.99")).build());
        order3.getItems().add(OrderItem.builder()
                .order(order3).product(charger).quantity(1).unitPrice(new BigDecimal("49.99")).build());
        orderRepository.save(order3);

        Order order4 = createOrder(seller, "David Lee", "david@buyer.com",
                OrderStatus.CONFIRMED, LocalDateTime.now().minusDays(1));
        order4.getItems().add(OrderItem.builder()
                .order(order4).product(laptop).quantity(1).unitPrice(new BigDecimal("1299.99")).build());
        order4.getItems().add(OrderItem.builder()
                .order(order4).product(headphones).quantity(1).unitPrice(new BigDecimal("249.99")).build());
        order4.getItems().add(OrderItem.builder()
                .order(order4).product(charger).quantity(1).unitPrice(new BigDecimal("49.99")).build());
        orderRepository.save(order4);

        Order order5 = createOrder(seller, "Emma Brown", "emma@buyer.com",
                OrderStatus.NEW, LocalDateTime.now().minusHours(3));
        order5.getItems().add(OrderItem.builder()
                .order(order5).product(phone).quantity(2).unitPrice(new BigDecimal("899.99")).build());
        orderRepository.save(order5);

        Order order6 = createOrder(seller, "Frank Davis", "frank@buyer.com",
                OrderStatus.CANCELLED, LocalDateTime.now().minusDays(8));
        order6.getItems().add(OrderItem.builder()
                .order(order6).product(tablet).quantity(1).unitPrice(new BigDecimal("499.99")).build());
        orderRepository.save(order6);

        // Reload orders with items for priority calculation
        Order o1 = orderRepository.findById(order1.getId()).orElseThrow();
        Order o2 = orderRepository.findById(order2.getId()).orElseThrow();
        Order o3 = orderRepository.findById(order3.getId()).orElseThrow();
        Order o4 = orderRepository.findById(order4.getId()).orElseThrow();

        // --- QUESTIONS ---

        saveQuestion(o1, laptop, "Alice Johnson",
                "I received the laptop but the charger cable appears damaged. I need a refund or replacement urgently.",
                QuestionStatus.OPEN);

        saveQuestion(o1, null, "Alice Johnson",
                "When will my order status be updated?",
                QuestionStatus.RESOLVED);

        saveQuestion(o2, phone, "Bob Martinez",
                "My package has not arrived yet. Tracking shows it's been in transit for 4 days. Missing shipment?",
                QuestionStatus.OPEN);

        saveQuestion(o2, headphones, "Bob Martinez",
                "Are the headphones compatible with iPhone?",
                QuestionStatus.RESOLVED);

        saveQuestion(o3, null, "Carol White",
                "I need to change my delivery address urgently before it ships.",
                QuestionStatus.OPEN);

        saveQuestion(o3, tablet, "Carol White",
                "Does the tablet come with a case?",
                QuestionStatus.OPEN);

        saveQuestion(o4, laptop, "David Lee",
                "The laptop I received is defective — screen has dead pixels. This is unacceptable.",
                QuestionStatus.OPEN);

        saveQuestion(o4, null, "David Lee",
                "Can I get an invoice for this order?",
                QuestionStatus.OPEN);

        // --- BUYER ORDERS (for @buyer.com login testing) ---

        Order buyerOrder1 = createOrder(seller, "Grace Kim", "grace@buyer.com",
                OrderStatus.CONFIRMED, LocalDateTime.now().minusDays(2));
        buyerOrder1.getItems().add(OrderItem.builder()
                .order(buyerOrder1).product(laptop).quantity(1).unitPrice(new BigDecimal("1299.99")).build());
        orderRepository.save(buyerOrder1);

        Order buyerOrder2 = createOrder(seller, "Grace Kim", "grace@buyer.com",
                OrderStatus.NEW, LocalDateTime.now().minusHours(6));
        buyerOrder2.getItems().add(OrderItem.builder()
                .order(buyerOrder2).product(headphones).quantity(1).unitPrice(new BigDecimal("249.99")).build());
        orderRepository.save(buyerOrder2);

        Order buyerOrder3 = createOrder(seller, "Henry Nash", "henry@buyer.com",
                OrderStatus.SHIPPED, LocalDateTime.now().minusDays(4));
        buyerOrder3.getItems().add(OrderItem.builder()
                .order(buyerOrder3).product(phone).quantity(1).unitPrice(new BigDecimal("899.99")).build());
        buyerOrder3.getItems().add(OrderItem.builder()
                .order(buyerOrder3).product(tablet).quantity(1).unitPrice(new BigDecimal("499.99")).build());
        orderRepository.save(buyerOrder3);

        log.info("Seeding complete.");
    }

    private Order createOrder(Seller seller, String buyerName, String buyerEmail,
                               OrderStatus status, LocalDateTime createdAt) {
        return Order.builder()
                .seller(seller)
                .buyerName(buyerName)
                .buyerEmail(buyerEmail)
                .status(status)
                .createdAt(createdAt)
                .build();
    }

    private void saveQuestion(Order order, Product product, String buyerName,
                               String text, QuestionStatus status) {
        LocalDateTime now = LocalDateTime.now();
        double score = priorityCalculator.calculate(text, order, now);
        Priority priority = priorityCalculator.toPriority(score);

        String email = order.getBuyerEmail();

        Question q = Question.builder()
                .order(order)
                .referencedProduct(product)
                .buyerName(buyerName)
                .authorEmail(email)
                .text(text)
                .status(status)
                .priority(priority)
                .priorityScore(score)
                .createdAt(order.getCreatedAt().plusHours(2))
                .build();

        Question saved = questionRepository.save(q);

        if (status == QuestionStatus.RESOLVED) {
            Answer answer = Answer.builder()
                    .question(saved)
                    .text("Thank you for reaching out. We have resolved your inquiry.")
                    .answeredAt(order.getCreatedAt().plusHours(5))
                    .build();
            saved.setAnswer(answer);
            questionRepository.save(saved);
        } else {
            notificationService.notifyIfHighPriority(saved);
        }
    }
}
