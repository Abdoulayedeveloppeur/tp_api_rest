package sn.edu.isepat.dbe6.tp_api_rest.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import sn.edu.isepat.dbe6.tp_api_rest.dto.ProductRequest;
import sn.edu.isepat.dbe6.tp_api_rest.dto.ProductResponse;
import sn.edu.isepat.dbe6.tp_api_rest.entity.Product;
import sn.edu.isepat.dbe6.tp_api_rest.exception.ResourceNotFoundException;
import sn.edu.isepat.dbe6.tp_api_rest.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    @DisplayName("Liste vide -> liste vide (et non null)")
    void findAll_listeVide() {
        when(productRepository.findAll()).thenReturn(List.of());

        assertThat(productService.findAll()).isEmpty();
    }

    @Test
    @DisplayName("Modification : les champs sont mis à jour, description peut devenir null")
    void update_modifieLesChamps() {
        Product existant = new Product("Riz", "Sac 25 kg", new BigDecimal("15000.00"));
        when(productRepository.findById(1L)).thenReturn(Optional.of(existant));

        ProductResponse response = productService.update(1L,
                new ProductRequest("  Riz parfumé ", null, new BigDecimal("17500.00")));

        assertThat(response.name()).isEqualTo("Riz parfumé");
        assertThat(response.description()).isNull();
        assertThat(response.price()).isEqualByComparingTo("17500.00");
    }

    @Test
    @DisplayName("Modification : produit absent -> ResourceNotFoundException (un PUT ne crée rien)")
    void update_produitAbsent() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(99L,
                new ProductRequest("Riz", null, BigDecimal.TEN)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Suppression : produit absent -> ResourceNotFoundException, rien n'est supprimé")
    void delete_produitAbsent() {
        when(productRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> productService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(productRepository, never()).deleteById(anyLong());
    }
}