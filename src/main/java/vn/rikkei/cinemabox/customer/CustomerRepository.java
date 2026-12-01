package vn.rikkei.cinemabox.customer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    boolean existsByEmailIgnoreCase(String email);

    /** Lọc theo hạng thành viên; phân trang và sắp xếp lấy từ Pageable. */
    Page<Customer> findByMemberLevel(String memberLevel, Pageable pageable);
}
