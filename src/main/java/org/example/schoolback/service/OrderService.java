package org.example.schoolback.service;

import org.example.schoolback.entity.*;
import org.example.schoolback.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Transactional
public class OrderService {
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private PresentService presentService;

    public Optional<Order> getById(Long orderId) {
        return orderRepository.findById(orderId);
    }

    public Page<Order> getByCustomerId(Long customerId, Pageable pageable) {
        final Optional<User> customer = userService.getUserById(customerId);
        if (customer.isEmpty()) {
            throw new IllegalArgumentException(String.format("Покупатель с идентификатором %s не найден", customerId));
        }

        return orderRepository.findAllByCustomer(customer.get(), pageable);
    }

    public Page<Order> getAll(Pageable pageable) {
        return orderRepository.findAll(pageable);
    }

    public Order makeOrder(Long customerId, Long presentId) {
        final Present present = presentService.getPresentById(presentId);
        final User customer = userService.changeCoinsForOrder(customerId, -present.getPriceCoins());
        if (present.getStock() <= 0) {
            throw new RuntimeException("Подарка нет в наличии");
        }

        final Order order = new Order();
        order.setCustomer(customer);
        order.setPresent(present);
        order.setStatus(OrderStatus.ORDERED);
        order.setOrderDate(LocalDateTime.now());
        validateCreate(order);

        presentService.setStock(present.getId(), present.getStock() - 1);
        return orderRepository.save(order);
    }

    public Order setStatusForOrder(Long orderId, OrderStatus status) {
        int updated = orderRepository.updateStatus(orderId, status, status.allowedPreviousStatuses());
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException(String.format("Заказ с идентификатором %s не найден", orderId)));
        if (updated == 0) {
            throw new IllegalArgumentException("Заказ нельзя перевести из текущего статуса в указанный");
        }
        if (status == OrderStatus.CANCELLED) {
            final Present present = order.getPresent();
            userService.changeCoinsForOrder(order.getCustomer().getId(), present.getPriceCoins());
            presentService.setStock(present.getId(), present.getStock() + 1);
        }
        return order;
    }


    private void validateCreate(Order order) {
        validateCommonFields(order);
    }


    protected void validateUpdate(Long orderId, Order updatedOrder) {
        validateCommonFields(updatedOrder);

        final Order existOrder = orderRepository.findById(orderId).get();

        if (!existOrder.getCustomer().getId().equals(updatedOrder.getCustomer().getId())) {
            throw new IllegalArgumentException("Нельзя изменить покупателя в заказе");
        }

        if (!existOrder.getPresent().getId().equals(updatedOrder.getPresent().getId())) {
            throw new IllegalArgumentException("Нельзя заменить подарок в заказе");
        }
    }

    private void validateCommonFields(Order order) {
        if (order.getCustomer() == null) {
            throw new IllegalArgumentException("Укажите покупателя заказа");
        } else if (!order.getCustomer().getRole().equals(Role.STUDENT)) {
            throw new IllegalArgumentException("Оформить заказ может только ученик");
        }

        if (order.getPresent() == null) {
            throw new IllegalArgumentException("Укажите подарок для заказа");
        }

        if (order.getOrderDate() == null) {
            throw new IllegalArgumentException("Укажите дату заказа");
        }

        if (order.getStatus() == null) {
            throw new IllegalArgumentException("Укажите статус заказа");
        }
    }
}
