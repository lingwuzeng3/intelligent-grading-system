const PHONE_PATTERN = /^(?:(?:\+?86[- ]?)?1[3-9]\d{9}|0\d{2,3}[- ]?\d{7,8})$/
const EMAIL_PATTERN = /^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$/
const ID_CARD_PATTERN = /^(?:\d{15}|\d{17}[\dXx])$/
const BUSINESS_CODE_PATTERN = /^[A-Za-z0-9][A-Za-z0-9_-]{1,49}$/

function optionalPatternValidator(pattern, message) {
  return (rule, value, callback) => {
    const normalized = value == null ? "" : String(value).trim()
    if (!normalized || pattern.test(normalized)) {
      callback()
      return
    }
    callback(new Error(message))
  }
}

export const validatePhone = optionalPatternValidator(PHONE_PATTERN, "请输入正确的手机号码或固定电话号码")
export const validateEmail = optionalPatternValidator(EMAIL_PATTERN, "请输入正确的邮箱地址")
export const validateIdCard = optionalPatternValidator(ID_CARD_PATTERN, "请输入正确的身份证号码")
export const validateBusinessCode = optionalPatternValidator(BUSINESS_CODE_PATTERN, "编码只能包含字母、数字、下划线和短横线")

export function buildRequiredRules(fieldLabels, changeFields = []) {
  return Object.keys(fieldLabels).reduce((rules, field) => {
    const isChangeField = changeFields.includes(field)
    rules[field] = [{
      required: true,
      message: `${isChangeField ? "请选择" : "请输入"}${fieldLabels[field]}`,
      trigger: isChangeField ? "change" : "blur"
    }]
    return rules
  }, {})
}
