package com.group.internet_store.service;

import com.group.internet_store.dto.ProductRequest;
import com.group.internet_store.dto.ProductResponse;
import com.group.internet_store.entity.Product;
import com.group.internet_store.entity.User;
import com.group.internet_store.exceptions.ProductNotFound;
import com.group.internet_store.exceptions.ProductsListIsEmpty;
import com.group.internet_store.exceptions.UserNotFound;
import com.group.internet_store.mapper.ProductMapper;
import com.group.internet_store.repository.ProductRepository;
import com.group.internet_store.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private ProductService productService;

    private Product product;
    private User user;
    private ProductRequest productRequest;
    private ProductResponse productResponse;

    @BeforeEach
    void setUp() {
         this.user = User.builder()
                .username("username")
                .password("password")
                .email("email")
                .build();
        this.product = Product.builder()
                .id(1L)
                .name("name")
                .description("description")
                .build();
        this.productRequest = ProductRequest.builder()
                .name("name")
                .description("description")
                .build();
        this.productResponse = ProductResponse.builder()
                .name("name")
                .description("description")
                .build();
    }

    @Nested
    @DisplayName("Create Product Tests")
    class CreateProductTests{
        @Test
        @DisplayName("Create Product Successfully")
        void createProduct_Success(){
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.of(user));
            when(productMapper.productRequestToProduct(productRequest)).thenReturn(product);
            when(productRepository.save(product)).thenReturn(product);
            when(productMapper.productToProductResponse(product)).thenReturn(productResponse);

            ProductResponse result = productService.createProduct(user.getUsername(), productRequest);

            assertNotNull(result);
            assertEquals(productResponse, result);
            assertEquals(user, product.getUser());

            verify(userRepository, times(1)).getOptionalUserByUsername(user.getUsername());
            verify(productMapper, times(1)).productRequestToProduct(productRequest);
            verify(productMapper,times(1)).productToProductResponse(product);
            verify(productRepository,times(1)).save(product);
        }

        @Test
        @DisplayName("Create Product User is Empty")
        void createProduct_UserIsEmpty(){
            when(userRepository.getOptionalUserByUsername(user.getUsername())).thenReturn(Optional.empty());

            UserNotFound exception = assertThrows(UserNotFound.class, () -> productService.createProduct(user.getUsername(), productRequest));

            assertEquals("User not found with username " + user.getUsername(), exception.getMessage());

            verify(userRepository, times(1)).getOptionalUserByUsername(user.getUsername());
            verifyNoInteractions(productRepository, productMapper);
        }
    }

    @Nested
    @DisplayName("Get All Products Tests")
    class GetAllProductsTest{
        @Test
        @DisplayName("Get All Products Successfully")
        void getAllProducts_Success(){
            Pageable pageable = PageRequest.of(0, 10);
            Page<Product> productPage = new PageImpl<Product>(List.of(product));

            when(productRepository.findAll(pageable)).thenReturn(productPage);
            when(productMapper.productToProductResponse(product)).thenReturn(productResponse);

            Page<ProductResponse> result = productService.getAllProducts(pageable);

            assertNotNull(result);
            assertEquals(1, result.getTotalElements());
            assertEquals(productResponse, result.getContent().get(0));

            verify(productRepository, times(1)).findAll(pageable);
            verify(productMapper, times(1)).productToProductResponse(product);
        }
        @Test
        @DisplayName("Get All Products Not Found")
        void getAllProducts_ProductNotFound(){
            Pageable pageable = PageRequest.of(0, 10);
            Page<Product> emptyPage = Page.empty(pageable);
            when(productRepository.findAll(pageable)).thenReturn(emptyPage);

            ProductsListIsEmpty exception = assertThrows(ProductsListIsEmpty.class, () -> productService.getAllProducts(pageable));

            assertEquals("No products found", exception.getMessage());

            verify(productRepository, times(1)).findAll(pageable);
            verifyNoInteractions(productMapper);
        }
    }

    @Nested
    @DisplayName("Get Product By Id Tests")
    class GetProductByIdTests{
        @Test
        @DisplayName("Get Product By Id Successfully")
        void getProductById_success(){
            when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));
            when(productMapper.productToProductResponse(product)).thenReturn(productResponse);

            ProductResponse result = productService.getProductById(product.getId());

            assertNotNull(result);
            assertEquals(productResponse, result);

            verify(productRepository, times(1)).findById(product.getId());
            verify(productMapper, times(1)).productToProductResponse(product);
        }
        @Test
        @DisplayName("Get Product By Id Not Found")
        void getProductById_NotFound(){
            when(productRepository.findById(product.getId())).thenReturn(Optional.empty());

            ProductNotFound exception = assertThrows(ProductNotFound.class, () -> productService.getProductById(product.getId()));

            assertEquals("Product not found with id " + product.getId(), exception.getMessage());

            verifyNoInteractions(productMapper);
        }
    }

    @Nested
    @DisplayName("Get Product By Name Tests")
    class GetProductByNameTests{
        @Test
        @DisplayName("Get Product By Name Successfully")
        void getProductByName_success(){
            when(productRepository.findByName(product.getName())).thenReturn(Optional.of(product));
            when(productMapper.productToProductResponse(product)).thenReturn(productResponse);

            ProductResponse result = productService.getProductByName(product.getName());

            assertNotNull(result);
            assertEquals(productResponse, result);

            verify(productRepository, times(1)).findByName(product.getName());
            verify(productMapper, times(1)).productToProductResponse(product);
        }
        @Test
        @DisplayName("Get Product By Name Not Found")
        void getProductByName_NotFound(){
            when(productRepository.findByName(product.getName())).thenReturn(Optional.empty());

            ProductNotFound exception = assertThrows(ProductNotFound.class, () -> productService.getProductByName(product.getName()));

            assertEquals("Product not found with name " + product.getName(), exception.getMessage());

            verifyNoInteractions(productMapper);
        }
    }

    @Nested
    @DisplayName("Update Product Tests")
    class UpdateProductTests{
        @Test
        @DisplayName("Update Product Successfully")
        void updateProduct_Success(){
            when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));
            when(productMapper.productToProductResponse(product)).thenReturn(productResponse);

            ProductResponse result = productService.updateProduct(product.getId(), productRequest);

            assertNotNull(result);
            assertEquals(productResponse, result);

            verify(productRepository, times(1)).findById(product.getId());
            verify(productMapper,times(1)).updateProductFromRequest(productRequest, product);
            verify(entityManager,times(1)).flush();
            verify(productMapper, times(1)).productToProductResponse(product);
        }
        @Test
        @DisplayName("Update Product Not Found")
        void updateProduct_NotFound(){
            when(productRepository.findById(product.getId())).thenReturn(Optional.empty());

            ProductNotFound exception = assertThrows(ProductNotFound.class, () -> productService.updateProduct(product.getId(), productRequest));

            assertEquals("Product not found with id: " + product.getId(), exception.getMessage());
            verifyNoInteractions(productMapper,entityManager);
        }
    }

    @Nested
    @DisplayName("Delete Product Tests")
    class DeleteProductTests{
        @Test
        @DisplayName("Delete Product Successfully")
        void deleteProduct_Success(){
            when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));

            productService.deleteProductById(product.getId());

            verify(productRepository, times(1)).findById(product.getId());
            verify(productRepository,times(1)).delete(product);
        }
        @Test
        @DisplayName("Delete Product Not Found")
        void deleteProduct_NotFound(){
            when(productRepository.findById(product.getId())).thenReturn(Optional.empty());

            ProductNotFound exception = assertThrows(ProductNotFound.class, () -> productService.deleteProductById(product.getId()));

            assertEquals("Product not found with id: " + product.getId(), exception.getMessage());
            verify(productRepository,never()).delete(any());
        }
    }
}