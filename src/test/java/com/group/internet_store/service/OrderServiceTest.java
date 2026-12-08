package com.group.internet_store.service;

import com.group.internet_store.dto.OrderResponse;
import com.group.internet_store.entity.*;
import com.group.internet_store.exceptions.CartNotFound;
import com.group.internet_store.exceptions.UserNotFound;
import com.group.internet_store.mapper.OrderMapper;
import com.group.internet_store.repository.CartRepository;
import com.group.internet_store.repository.OrderRepository;
import com.group.internet_store.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.parameters.P;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrderMapper orderMapper;

    @InjectMocks
    private OrderService orderService;

    private Order order;
    private User user;
    private Cart cart;
    private CartItem cartItem;
    private Product product;
    private OrderResponse orderResponse;
    private LocalDateTime dateTime = LocalDateTime.of(2026,12,8,20, 0);

    @BeforeEach
    void setUp(){
        this.order = Order.builder()
                .id(1L)
                .orderAddress("orderAddress")
                .orderDate(dateTime)
                .orderItems(new ArrayList<>())
                .orderStatus("CREATED")
                .build();
        this.user = User.builder()
                .id(1L)
                .username("username")
                .password("password")
                .email("email")
                .roles(new HashSet<>())
                .products(new ArrayList<>())
                .build();
        this.orderResponse = OrderResponse.builder()
                .orderAddress("orderAddress")
                .orderDate(dateTime)
                .orderItems(new ArrayList<>())
                .orderStatus("CREATED")
                .build();
        this.cart = Cart.builder()
                .id(1L)
                .user(null)
                .cartItems(new ArrayList<>())
                .build();
        this.cartItem = CartItem.builder()
                .id(1L)
                .cart(null)
                .product(null)
                .quantity(1)
                .build();
        this.product = Product.builder()
                .price(BigDecimal.TEN)
                .build();
    }

    @Nested
    @DisplayName("Get Order Tests")
    class GetOrderTests{
        @Test
        @DisplayName("should return order correctly")
        void shouldReturnOrder(){
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(orderRepository.findAllByUserId(user.getId())).thenReturn(List.of(order));
            when(orderMapper.orderToOrderResponse(order)).thenReturn(orderResponse);

            List<OrderResponse> result = orderService.getOrders(principal);

            assertNotNull(result);
            assertEquals(1,result.size());
            assertEquals(orderResponse, result.get(0));

            verify(userRepository).getOptionalUserByUsername(user.getUsername());
            verify(orderRepository).findAllByUserId(user.getId());
            verify(orderMapper).orderToOrderResponse(order);
        }
        @Test
        @DisplayName("should throw UserNotFound")
        void shouldThrowUserNotFound(){
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn("unknownUser");
            when(userRepository.getOptionalUserByUsername("unknownUser")).thenReturn(Optional.empty());

            UserNotFound exception = assertThrows(UserNotFound.class, ()-> orderService.getOrders(principal));

            assertEquals("User not found", exception.getMessage());

            verifyNoInteractions(orderRepository,orderMapper);
            verifyNoMoreInteractions(userRepository);
        }
        @Test
        @DisplayName("should return empty list")
        void shouldReturnEmptyList(){
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(orderRepository.findAllByUserId(user.getId())).thenReturn(List.of());

            List<OrderResponse> result = orderService.getOrders(principal);

            assertNotNull(result);
            assertTrue(result.isEmpty());
            verifyNoInteractions(orderMapper);
        }
    }
    @Nested
    @DisplayName("Order Tests")
    class OrderTests{
        @Test
        @DisplayName("should order successfully")
        void shouldOrderSuccessfully(){
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            cartItem.setProduct(product);
            cart.getCartItems().add(cartItem);
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));
            when(orderRepository.save(any(Order.class))).thenReturn(order);
            when(orderMapper.orderToOrderResponse(order)).thenReturn(orderResponse);

            OrderResponse result = orderService.order(principal,order.getOrderAddress());

            assertNotNull(result);
            assertEquals(orderResponse,result);

            ArgumentCaptor<Order> argumentCaptor = ArgumentCaptor.forClass(Order.class);
            verify(orderRepository).save(argumentCaptor.capture());
            Order savedOrder = argumentCaptor.getValue();
            assertEquals(user,savedOrder.getUser());
            assertEquals(order.getOrderAddress(), savedOrder.getOrderAddress());
            assertEquals(order.getOrderStatus(), savedOrder.getOrderStatus());
            assertEquals(1,savedOrder.getOrderItems().size());

            OrderItem orderItem = savedOrder.getOrderItems().get(0);
            assertEquals(cartItem.getQuantity(), orderItem.getQuantity());
            assertEquals(savedOrder, orderItem.getOrder());
            assertEquals(product,orderItem.getProduct());
            assertEquals(product.getPrice(), orderItem.getPrice());
            BigDecimal sub = product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            assertEquals(sub, orderItem.getSubTotal());
            assertEquals(sub,savedOrder.getTotalPrice());
            assertTrue(cart.getCartItems().isEmpty());
        }
        @Test
        @DisplayName("should throw CartNotFound when cart is empty")
        void shouldThrowCartNotFound(){
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));

            CartNotFound exception = assertThrows(CartNotFound.class, ()-> orderService.order(principal, order.getOrderAddress()));

            assertEquals("Cart is empty", exception.getMessage());
            verifyNoInteractions(orderRepository,orderMapper);
        }
    }
}