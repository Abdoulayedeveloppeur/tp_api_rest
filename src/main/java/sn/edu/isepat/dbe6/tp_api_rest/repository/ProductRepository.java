package sn.edu.isepat.dbe6.tp_api_rest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.edu.isepat.dbe6.tp_api_rest.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {
}