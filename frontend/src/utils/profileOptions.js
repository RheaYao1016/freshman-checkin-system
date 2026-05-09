/**
 * 学生个人资料下拉选项常量。
 * 包括性别、民族、政治面貌、交通方式、紧急联系人关系等。
 */
export const GENDER_OPTIONS = ['男', '女'];

export const NATION_OPTIONS = [
  '汉族',
  '蒙古族',
  '回族',
  '藏族',
  '维吾尔族',
  '苗族',
  '彝族',
  '壮族',
  '布依族',
  '朝鲜族',
  '满族',
  '侗族',
  '瑶族',
  '白族',
  '土家族',
  '哈尼族',
  '哈萨克族',
  '傣族',
];

export const POLITICAL_STATUS_OPTIONS = [
  '中共党员',
  '中共预备党员',
  '共青团员',
  '群众',
  '其他',
];

export const TRANSPORT_OPTIONS = ['高铁', '火车', '飞机', '大巴', '自驾', '网约车', '其他'];

export const CONTACT_RELATION_OPTIONS = ['父亲', '母亲', '兄弟', '姐妹', '祖父', '祖母', '其他'];

export const PICKUP_OPTIONS = [
  { label: '需要', value: 1 },
  { label: '不需要', value: 0 },
];

export const PHONE_RULE = /^1\d{10}$/;
