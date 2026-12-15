// Imagem do produto e ícone do insumo escolhidos pelo nome (ilustrações próprias em assets/ilustracoes).
// Sem correspondência: o componente mostra o ícone padrão, então produtos novos continuam funcionando.
import boloCenoura   from '../assets/ilustracoes/bolo-cenoura.svg'
import boloChocolate from '../assets/ilustracoes/bolo-chocolate.svg'
import brigadeiro    from '../assets/ilustracoes/brigadeiro.svg'
import paoDeMel      from '../assets/ilustracoes/pao-de-mel.svg'

export const normalize = s => (s ?? '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase()

const hasWord = (text, word) => new RegExp(`\\b${word}`).test(text)

// Ordem importa: o mais específico primeiro ("Brigadeiro de chocolate" é brigadeiro).
const PRODUCT_IMAGES = [
  ['brigadeiro', brigadeiro],
  ['pao de mel', paoDeMel],
  ['cenoura',    boloCenoura],
  ['chocolate',  boloChocolate],
]

export function productImage(name) {
  const n = normalize(name)
  const hit = PRODUCT_IMAGES.find(([key]) => hasWord(n, key))
  return hit ? hit[1] : null
}

const INGREDIENT_ICONS = [
  [['ovo'],                                'egg'],
  [['leite', 'creme', 'nata'],             'water_drop'],
  [['farinha', 'trigo', 'fuba', 'amido', 'acucar', 'fermento'], 'grain'],
  [['chocolate', 'cacau'],                 'cookie'],
  [['mel'],                                'hive'],
  [['manteiga', 'oleo', 'margarina'],      'oil_barrel'],
  [['cenoura', 'morango', 'fruta', 'limao', 'laranja', 'coco'], 'nutrition'],
]

export function ingredientIcon(name) {
  const n = normalize(name)
  const hit = INGREDIENT_ICONS.find(([words]) => words.some(w => hasWord(n, w)))
  return hit ? hit[1] : 'grocery'
}
