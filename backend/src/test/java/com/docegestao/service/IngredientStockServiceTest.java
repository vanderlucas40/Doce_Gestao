package com.docegestao.service;

import com.docegestao.entity.Ingredient;
import com.docegestao.entity.IngredientStock;
import com.docegestao.repository.IngredientRepository;
import com.docegestao.repository.IngredientStockRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Listagem do estoque de insumos por loja (RF11, DEF-22). */
@ExtendWith(MockitoExtension.class)
class IngredientStockServiceTest {

    @Mock IngredientStockRepository ingredientStockRepository;
    @Mock IngredientRepository      ingredientRepository;
    @Mock StoreService              storeService;
    @Mock IngredientService         ingredientService;
    @Mock StockMovementService      movementService;

    @InjectMocks IngredientStockService service;

    @Test
    @DisplayName("CT-EST-06: insumo recém-cadastrado aparece na loja com quantidade 0 (DEF-22)")
    void insumoSemRegistroApareceComZero() {
        var loja    = SaleServiceTest.store(1L, "Loja Centro");
        var acucar  = ingredient(5L, "Açúcar", "2.000");
        var cacau   = ingredient(9L, "Cacau em Pó", "0.500");
        var estoque = new IngredientStock();
        estoque.setId(50L);
        estoque.setStore(loja);
        estoque.setIngredient(acucar);
        estoque.setQuantity(new BigDecimal("8.000"));
        when(ingredientStockRepository.findByStoreId(1L)).thenReturn(List.of(estoque));
        when(ingredientRepository.findByActiveTrue()).thenReturn(List.of(acucar, cacau));

        var lista = service.findByStore(1L);

        assertThat(lista).extracting(r -> r.ingredientName).containsExactly("Açúcar", "Cacau em Pó");
        assertThat(lista.get(0).quantity).isEqualByComparingTo("8.000");
        assertThat(lista.get(0).stockId).isEqualTo(50L);
        var novo = lista.get(1);
        assertThat(novo.ingredientId).isEqualTo(9L);
        assertThat(novo.stockId).isNull();
        assertThat(novo.quantity).isEqualByComparingTo("0");
        assertThat(novo.belowMinimum).isTrue();
    }

    private static Ingredient ingredient(Long id, String name, String min) {
        var i = new Ingredient();
        i.setId(id);
        i.setName(name);
        i.setUnit("kg");
        i.setMinQuantity(new BigDecimal(min));
        return i;
    }
}
