import { describe, it, expect } from 'vitest'
import { productImage, ingredientIcon } from './productImage'
import boloCenoura   from '../assets/ilustracoes/bolo-cenoura.svg'
import boloChocolate from '../assets/ilustracoes/bolo-chocolate.svg'
import brigadeiro    from '../assets/ilustracoes/brigadeiro.svg'
import paoDeMel      from '../assets/ilustracoes/pao-de-mel.svg'

describe('imagens de produtos e ícones de insumos', () => {
  it('CT-FE-24: produto de demonstração recebe a ilustração certa, sem depender de acento ou maiúscula', () => {
    expect(productImage('Bolo de Cenoura')).toBe(boloCenoura)
    expect(productImage('Bolo de Chocolate')).toBe(boloChocolate)
    expect(productImage('Brigadeiro (6un)')).toBe(brigadeiro)
    expect(productImage('Pão de Mel (4un)')).toBe(paoDeMel)
    expect(productImage('PAO DE MEL')).toBe(paoDeMel)
    expect(productImage('Brigadeiro de Chocolate')).toBe(brigadeiro)
  })

  it('CT-FE-25: produto sem ilustração e nome vazio caem no ícone padrão', () => {
    expect(productImage('Torta de Limão')).toBeNull()
    expect(productImage('')).toBeNull()
    expect(productImage(undefined)).toBeNull()
  })

  it('CT-FE-26: insumo recebe ícone pelo tipo; desconhecido usa o genérico', () => {
    expect(ingredientIcon('Ovos')).toBe('egg')
    expect(ingredientIcon('Leite Condensado')).toBe('water_drop')
    expect(ingredientIcon('Farinha de Trigo')).toBe('grain')
    expect(ingredientIcon('Açúcar')).toBe('grain')
    expect(ingredientIcon('Chocolate em Pó')).toBe('cookie')
    expect(ingredientIcon('Mel')).toBe('hive')
    expect(ingredientIcon('Caramelo')).toBe('grocery')
    expect(ingredientIcon('Embalagem')).toBe('grocery')
  })
})
