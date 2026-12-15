package com.docegestao.service;

import com.docegestao.dto.IngredientStockResponse;
import com.docegestao.dto.IngredientStockUpdateRequest;
import com.docegestao.entity.IngredientStock;
import com.docegestao.repository.IngredientRepository;
import com.docegestao.repository.IngredientStockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class IngredientStockService {

    private final IngredientStockRepository ingredientStockRepository;
    private final IngredientRepository ingredientRepository;
    private final StoreService storeService;
    private final IngredientService ingredientService;
    private final StockMovementService movementService;

    /**
     * Estoque de insumos da loja. Insumos ativos ainda sem registro na loja (ex.: recém-cadastrados)
     * entram com quantidade 0, para que o primeiro estoque possa ser lançado pela tela (DEF-22).
     */
    public List<IngredientStockResponse> findByStore(Long storeId) {
        storeService.getOrThrow(storeId);
        var result = new ArrayList<>(ingredientStockRepository.findByStoreId(storeId)
                .stream().map(IngredientStockResponse::from).toList());
        var withStock = result.stream().map(r -> r.ingredientId).collect(Collectors.toSet());
        ingredientRepository.findByActiveTrue().stream()
                .filter(i -> !withStock.contains(i.getId()))
                .map(IngredientStockResponse::empty)
                .forEach(result::add);
        result.sort(Comparator.comparing(r -> r.ingredientName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public List<IngredientStockResponse> findLowStock(Long storeId) {
        return ingredientStockRepository.findLowStockByStore(storeId)
                .stream().map(IngredientStockResponse::from).toList();
    }

    @Transactional
    public IngredientStockResponse upsert(Long storeId, Long ingredientId, IngredientStockUpdateRequest req) {
        var store      = storeService.getOrThrow(storeId);
        var ingredient = ingredientService.getOrThrow(ingredientId);

        var stock = ingredientStockRepository
                .findByStoreIdAndIngredientId(storeId, ingredientId)
                .orElseGet(() -> {
                    var s = new IngredientStock();
                    s.setStore(store);
                    s.setIngredient(ingredient);
                    return s;
                });

        var previous = stock.getQuantity() == null ? java.math.BigDecimal.ZERO : stock.getQuantity();
        stock.setQuantity(req.getQuantity());
        var saved = ingredientStockRepository.save(stock);
        movementService.recordIngredient(store, ingredient, previous, req.getQuantity(), req.getReason());
        return IngredientStockResponse.from(saved);
    }
}
