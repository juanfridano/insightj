package dev.insightj.demo.seed;

import dev.insightj.demo.domain.Customer;
import dev.insightj.demo.domain.CustomerOrder;
import dev.insightj.demo.domain.OrderStatus;
import dev.insightj.demo.domain.Product;
import dev.insightj.demo.repository.CustomerRepository;
import dev.insightj.demo.repository.OrderRepository;
import dev.insightj.demo.repository.ProductRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Component
public class DemoDataSeeder implements ApplicationRunner {
    private static final int CUSTOMER_COUNT = 500;
    private static final int PRODUCT_COUNT = 1_000;
    private static final int ORDER_COUNT = 500;
    private static final int ITEMS_PER_ORDER = 6;

    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public DemoDataSeeder(
            CustomerRepository customerRepository,
            ProductRepository productRepository,
            OrderRepository orderRepository
    ) {
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (orderRepository.count() > 0) {
            return;
        }

        List<Customer> customers = seedCustomers();
        List<Product> products = seedProducts();
        seedOrders(customers, products);
    }

    private List<Customer> seedCustomers() {
        List<Customer> customers = new ArrayList<>(CUSTOMER_COUNT);
        for (int i = 1; i <= CUSTOMER_COUNT; i++) {
            customers.add(new Customer("Customer " + i, "customer" + i + "@example.test"));
        }
        return customerRepository.saveAll(customers);
    }

    private List<Product> seedProducts() {
        List<Product> products = new ArrayList<>(PRODUCT_COUNT);
        for (int i = 1; i <= PRODUCT_COUNT; i++) {
            products.add(new Product("SKU-" + String.format("%04d", i), "Demo Product " + i, 500 + (i * 17L % 20_000)));
        }
        return productRepository.saveAll(products);
    }

    private void seedOrders(List<Customer> customers, List<Product> products) {
        Instant now = Instant.parse("2026-05-08T00:00:00Z");
        OrderStatus[] statuses = OrderStatus.values();
        List<CustomerOrder> orders = new ArrayList<>(ORDER_COUNT);

        for (int orderIndex = 0; orderIndex < ORDER_COUNT; orderIndex++) {
            Customer customer = customers.get(orderIndex % customers.size());
            CustomerOrder order = new CustomerOrder(
                    "ORD-" + String.format("%05d", orderIndex + 1),
                    customer,
                    now.minus(orderIndex, ChronoUnit.MINUTES),
                    statuses[orderIndex % statuses.length]
            );

            for (int itemIndex = 0; itemIndex < ITEMS_PER_ORDER; itemIndex++) {
                int productIndex = (orderIndex * ITEMS_PER_ORDER + itemIndex) % products.size();
                Product product = products.get(productIndex);
                order.addItem(product, 1 + ((orderIndex + itemIndex) % 4), product.getPriceCents());
            }

            orders.add(order);
        }

        orderRepository.saveAll(orders);
    }
}
