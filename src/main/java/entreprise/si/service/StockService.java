package entreprise.si.service;

import entreprise.si.model.Stock;
import entreprise.si.repository.StockRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class StockService {

    private final StockRepository stockRepository;

    public StockService(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    public List<Stock> findAll() {
        return stockRepository.findAllAvecRelations();
    }

    public List<Stock> findByDepartementId(Integer departementId) {
        return stockRepository.findByDepartementId(departementId);
    }

    public Optional<Stock> findById(Integer id) {
        return stockRepository.findById(id);
    }

    public Stock save(Stock stock) {
        return stockRepository.save(stock);
    }

    public void deleteById(Integer id) {
        stockRepository.deleteById(id);
    }
}
