package com.group.internet_store.service;

import com.group.internet_store.dto.CartResponse;
import com.group.internet_store.entity.Cart;
import com.group.internet_store.entity.CartItem;
import com.group.internet_store.entity.Product;
import com.group.internet_store.entity.User;
import com.group.internet_store.exceptions.CartNotFound;
import com.group.internet_store.exceptions.MustBeGreaterThanZero;
import com.group.internet_store.exceptions.ProductNotFound;
import com.group.internet_store.exceptions.UserNotFound;
import com.group.internet_store.mapper.CartMapper;
import com.group.internet_store.repository.CartRepository;
import com.group.internet_store.repository.ProductRepository;
import com.group.internet_store.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.Principal;
import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    CartRepository cartRepository;

    @Mock
    UserRepository userRepository;

    @Mock
    ProductRepository productRepository;

    @Mock
    CartMapper cartMapper;

    @InjectMocks
    CartService cartService;

    private User user;
    private Cart cart;
    private CartResponse cartResponse;
    private Product product;

    @BeforeEach
    void setUp() {
        this.user = User.builder()
                .id(1L)
                .username("username")
                .password("password")
                .products(new ArrayList<>())
                .build();
        this.cart = Cart.builder()
                .id(1L)
                .user(null)
                .cartItems(new ArrayList<>())
                .build();
        this.cartResponse = CartResponse.builder()
                .id(1L)
                .cartItems(new ArrayList<>())
                .build();
        this.product = Product.builder()
                .id(1L)
                .name("product")
                .description("product")
                .build();
    }

    @Nested
    @DisplayName("Get Cart Tests")
    class GetCartTests {
        @Test
        @DisplayName("Get Cart Success")
        void getCart_Success() {
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));
            when(cartMapper.cartToCartResponse(cart)).thenReturn(cartResponse);

            CartResponse result = cartService.getCartByUser(principal);

            assertNotNull(result);
            assertEquals(cartResponse, result);

            verify(cartRepository).findByUserId(user.getId());
            verifyNoMoreInteractions(cartRepository,userRepository);
        }
        @Test
        @DisplayName("Get Cart User Not Found From Principal")
        void getCart_UserNotFoundFromPrincipal() {
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.empty());

            UserNotFound exception = assertThrows(UserNotFound.class, () -> cartService.getCartByUser(principal));

            assertEquals("User Not Found", exception.getMessage());
            verifyNoInteractions(cartRepository,cartMapper);
            verifyNoMoreInteractions(userRepository);
        }
        @Test
        @DisplayName("Get Cart OrElseGet Success")
        void getCart_OrElseGet_Success() {
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.empty());
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(cartRepository.save(any(Cart.class))).thenReturn(cart);
            when(cartMapper.cartToCartResponse(cart)).thenReturn(cartResponse);

            CartResponse result = cartService.getCartByUser(principal);

            assertNotNull(result);
            assertEquals(cartResponse, result);

            ArgumentCaptor<Cart> cartCaptor = ArgumentCaptor.forClass(Cart.class);
            verify(cartRepository).save(cartCaptor.capture());
            assertEquals(user, cartCaptor.getValue().getUser());
        }
    }
    @Nested
    @DisplayName("Clear Cart Tests")
    class ClearCartTests {
        @Test
        @DisplayName("Clear Cart Success")
        void clearCart_Success() {
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            cart.getCartItems().add(new CartItem());
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);
            when(cartMapper.cartToCartResponse(cart)).thenReturn(cartResponse);

            CartResponse result = cartService.clearCart(principal);

            assertNotNull(result);
            assertEquals(cartResponse, result);
            verify(cartRepository).save(cart);
            assertTrue(cart.getCartItems().isEmpty());
        }
        @Test
        @DisplayName("Clear Cart Cart Not Found")
        void clearCart_CartNotFound() {
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.empty());

            CartNotFound exception = assertThrows(CartNotFound.class, ()-> cartService.clearCart(principal));

            assertEquals("Cart not found", exception.getMessage());
            verifyNoInteractions(cartMapper);
            verifyNoMoreInteractions(cartRepository,userRepository);
        }
    }
    @Nested
    @DisplayName("Add Product To Cart Tests")
    class AddProductToCartTests {
        @Test
        @DisplayName("Add Product To Cart Success")
        void addProductToCart_Success() {
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            CartItem cartItem = new CartItem();
            cartItem.setProduct(product);
            cart.getCartItems().add(cartItem);
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);
            when(cartMapper.cartToCartResponse(cart)).thenReturn(cartResponse);

            CartResponse result = cartService.addProductToCart(principal, product.getId(), 1);

            assertNotNull(result);
            assertEquals(cartResponse, result);
            assertEquals(cartItem, cart.getCartItems().get(0));

            verify(cartRepository).save(cart);
        }
        @ParameterizedTest
        @ValueSource(ints = {0,-1,-5})
        @DisplayName("Add Product To Cart Invalid Quantity")
        void addProductToCart_InvalidQuantity(int InvalidQuantity){
            Principal principal = mock(Principal.class);
            MustBeGreaterThanZero exception = assertThrows(MustBeGreaterThanZero.class, ()-> cartService.addProductToCart(principal, product.getId(),InvalidQuantity));

            assertEquals("Quantity must be positive and greater than 0", exception.getMessage());
            verifyNoInteractions(cartRepository,userRepository,cartMapper, productRepository);
        }
        @Test
        @DisplayName("Add Product To Cart New Product")
        void addProductToCart_NewProduct(){
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));
            when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));
            when(cartRepository.save(cart)).thenReturn(cart);
            when(cartMapper.cartToCartResponse(cart)).thenReturn(cartResponse);

            CartResponse result = cartService.addProductToCart(principal, product.getId(),5);

            assertNotNull(result);
            assertEquals(cartResponse, result);
            assertEquals(1, cart.getCartItems().size());
            CartItem cartItem = cart.getCartItems().get(0);
            assertEquals(cart,cartItem.getCart());
            assertEquals(product,cartItem.getProduct());
            assertEquals(5,cartItem.getQuantity());
            verify(cartRepository).save(cart);
        }
        @ParameterizedTest
        @CsvSource({
                "2, 3, 5",
                "10,5,15",
                "3,4,7"
        })
        @DisplayName("Increases Quantity Correctly")
        void increasesQuantityCorrectly(int initialQty, int addQty, int expectedQty){
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            CartItem cartItem = new CartItem();
            cartItem.setProduct(product);
            cartItem.setQuantity(initialQty);
            cart.getCartItems().add(cartItem);
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);
            when(cartMapper.cartToCartResponse(cart)).thenReturn(cartResponse);

            CartResponse result = cartService.addProductToCart(principal, product.getId(), addQty);

            assertNotNull(result);
            assertEquals(cartResponse, result);
            assertEquals(1,cart.getCartItems().size());
            CartItem savedItem = cart.getCartItems().get(0);
            assertEquals(cartItem, savedItem);
            assertEquals(expectedQty, savedItem.getQuantity());

            verify(cartRepository).save(cart);
        }
        @Test
        @DisplayName("Product Not Found")
        void productNotFound(){
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));
            when(productRepository.findById(product.getId())).thenReturn(Optional.empty());

            ProductNotFound exception = assertThrows(ProductNotFound.class, ()-> cartService.addProductToCart(principal, product.getId(), 1));

            assertEquals("Product not found", exception.getMessage());
            verifyNoMoreInteractions(userRepository,cartRepository,productRepository);
            verifyNoInteractions(cartMapper);
        }
        @Test
        @DisplayName("should create new cart and add product when cart does not exist")
        void shouldCreateNewCartAndAddProduct() {
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));

            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.empty());
            when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));
            when(cartRepository.save(any(Cart.class))).thenReturn(cart);
            when(cartMapper.cartToCartResponse(cart)).thenReturn(cartResponse);

            CartResponse result = cartService.addProductToCart(principal, product.getId(), 2);

            assertNotNull(result);
            assertEquals(cartResponse, result);
            assertEquals(1, cart.getCartItems().size());
            verify(cartRepository, times(2)).save(any(Cart.class));
        }
    }
    @Nested
    @DisplayName("Update Product Quantity Tests")
    class UpdateProductQuantity{
        @Test
        @DisplayName("should set positive quantity")
        void shouldSetPositiveQuantity(){
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            CartItem cartItem = new CartItem();
            cartItem.setProduct(product);
            cartItem.setCart(cart);
            cartItem.setQuantity(2);
            cart.getCartItems().add(cartItem);
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);
            when(cartMapper.cartToCartResponse(cart)).thenReturn(cartResponse);

            CartResponse result = cartService.updateProductQuantity(principal, product.getId(), 5);

            assertNotNull(result);
            assertEquals(cartResponse,result);
            assertEquals(1,cart.getCartItems().size());
            CartItem savedItem = cart.getCartItems().get(0);
            assertEquals(product,savedItem.getProduct());
            assertEquals(5, savedItem.getQuantity());
            verify(cartRepository).save(cart);
        }
        @ParameterizedTest
        @ValueSource(ints = {0,-5,-10})
        @DisplayName("should remove product when negative or zero quantity")
        void shouldRemove(int negativeOrZeroQty){
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            CartItem cartItem = new CartItem();
            cartItem.setProduct(product);
            cartItem.setCart(cart);
            cartItem.setQuantity(2);
            cart.getCartItems().add(cartItem);
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);
            when(cartMapper.cartToCartResponse(cart)).thenReturn(cartResponse);

            CartResponse result = cartService.updateProductQuantity(principal, product.getId(), negativeOrZeroQty);

            assertNotNull(result);
            assertEquals(cartResponse,result);
            assertTrue(cart.getCartItems().isEmpty());
            verify(cartRepository).save(cart);
        }
        @Test
        @DisplayName("should throw CartNotFound when cart does not exist")
        void shouldThrowCartNotFound() {
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.empty());

            CartNotFound exception = assertThrows(
                    CartNotFound.class,
                    () -> cartService.updateProductQuantity(principal, product.getId(), 5)
            );

            assertEquals("Cart not found", exception.getMessage());
            verify(cartRepository, never()).save(any());
            verifyNoInteractions(cartMapper);
        }
        @Test
        @DisplayName("should throw ProductNotFound when product is not in cart")
        void shouldThrowProductNotFound() {
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));

            ProductNotFound exception = assertThrows(
                    ProductNotFound.class,
                    () -> cartService.updateProductQuantity(principal, product.getId(), 5)
            );

            assertEquals("Product not found in cart", exception.getMessage());
            verify(cartRepository, never()).save(any());
            verifyNoInteractions(cartMapper);
        }
    }
    @Nested
    @DisplayName("Delete Cart Item Tests")
    class DeleteCartItemTests{
        @Test
        @DisplayName("should delete cartItem successfully")
        void shouldDeleteCartItem(){
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            CartItem cartItem = new CartItem();
            cartItem.setProduct(product);
            cart.getCartItems().add(cartItem);
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);
            when(cartMapper.cartToCartResponse(cart)).thenReturn(cartResponse);

            CartResponse result = cartService.deleteCartItem(principal,product.getId());

            assertNotNull(result);
            assertEquals(cartResponse, result);
            assertTrue(cart.getCartItems().isEmpty());
            verify(cartRepository).save(cart);
        }
        @Test
        @DisplayName("should throw CartNotFound when cart does not exist")
        void shouldThrowCartNotFound_WhenCartDoesNotExist() {
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.empty());

            CartNotFound exception = assertThrows(
                    CartNotFound.class,
                    () -> cartService.deleteCartItem(principal, product.getId())
            );

            assertEquals("Cart not found", exception.getMessage());
            verify(cartRepository, never()).save(any());
            verifyNoInteractions(cartMapper);
        }
        @Test
        @DisplayName("should throw ProductNotFound when product is not in cart")
        void shouldThrowProductNotFound_WhenProductNotInCart() {
            Principal principal = mock(Principal.class);
            when(principal.getName()).thenReturn(user.getUsername());
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(cartRepository.findByUserId(user.getId())).thenReturn(Optional.of(cart));

            ProductNotFound exception = assertThrows(
                    ProductNotFound.class,
                    () -> cartService.deleteCartItem(principal, product.getId())
            );

            assertEquals("Product not found in cart", exception.getMessage());
            verify(cartRepository, never()).save(any());
            verifyNoInteractions(cartMapper);
        }
    }

}