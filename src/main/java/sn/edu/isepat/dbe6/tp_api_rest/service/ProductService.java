package sn.edu.isepat.dbe6.tp_api_rest.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.edu.isepat.dbe6.tp_api_rest.dto.ProductRequest;
import sn.edu.isepat.dbe6.tp_api_rest.dto.ProductResponse;
import sn.edu.isepat.dbe6.tp_api_rest.entity.Product;
import sn.edu.isepat.dbe6.tp_api_rest.exception.ResourceNotFoundException;
import sn.edu.isepat.dbe6.tp_api_rest.repository.ProductRepository;

import java.util.List;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return ProductResponse.from(getProduct(id));
    }

    public ProductResponse create(ProductRequest request) {
        Product product = new Product(request.name().trim(), request.description(), request.price());
        return ProductResponse.from(productRepository.save(product));
    }

    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getProduct(id);   // 404 si absent : un PUT ne crée pas de ressource
        product.setName(request.name().trim());
        product.setDescription(request.description());   // peut être null
        product.setPrice(request.price());
        return ProductResponse.from(product);
    }

    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Produit", id);
        }
        productRepository.deleteById(id);
    }

    private Product getProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", id));
    }
}