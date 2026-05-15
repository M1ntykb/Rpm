export default {
  // 路由国际化
  route: {
    dashboard: '首页',
    document: '项目文档'
  },
  // 登录页面国际化
  login: {
    brandTitle: '科研项目管理系统',
    brandDesc: '以数据为准绳，让科研管理更透明、更可追溯。',
    brandEdition: '企业版',
    brandLine: '精准洞察，支撑高质量科研管理。',
    pageTitle: '欢迎登录',
    pageDesc: '进入科研项目管理工作台',
    tenant: '租户',
    selectPlaceholder: '请选择/输入公司名称',
    username: '用户名',
    password: '密码',
    newPassword: '新密码',
    confirmPassword: '确认密码',
    forgotPassword: '忘记密码？',
    resetPassword: '重置密码',
    resetPasswordSuccess: '密码重置成功，请使用新密码登录',
    cancel: '取消',
    login: '登 录',
    logging: '登 录 中...',
    code: '验证码',
    rememberPassword: '记住我',
    switchRegisterPage: '立即注册',
    rule: {
      tenantId: {
        required: '请输入您的租户编号'
      },
      username: {
        required: '请输入您的账号'
      },
      password: {
        required: '请输入您的密码'
      },
      newPassword: {
        required: '请输入新密码',
        length: '新密码长度必须介于 {min} 和 {max} 之间'
      },
      confirmPassword: {
        required: '请再次输入新密码',
        equalToPassword: '两次输入的密码不一致'
      },
      code: {
        required: '请输入验证码'
      }
    },
    error: {
      captchaInvalid: '验证码错误或已失效，请重新输入',
      userNotExists: '账号不存在，请检查用户名后重试',
      userNotExistsForReset: '未找到该账号，无法重置密码',
      passwordNotMatch: '两次密码输入不一致，请重新确认',
      tenantInvalid: '当前租户状态异常（不存在/停用/过期），请联系管理员'
    },
    social: {
      wechat: '微信登录',
      maxkey: 'MaxKey登录',
      topiam: 'TopIam登录',
      gitee: 'Gitee登录',
      github: 'Github登录'
    }
  },
  // 注册页面国际化
  register: {
    brandTitle: '科研项目管理系统',
    brandDesc: '统一入口、规范流程、全程留痕。',
    brandEdition: '企业版',
    brandLine: '创建账户后即可进入科研项目协同管理。',
    pageTitle: '创建账号',
    pageDesc: '注册后即可使用科研项目管理功能',
    registerDisabled: '当前租户未开启注册，请联系管理员开通后再试',
    systemPrompt: '系统提示',
    selectPlaceholder: '请选择/输入公司名称',
    username: '用户名',
    password: '密码',
    confirmPassword: '确认密码',
    register: '注 册',
    registering: '注 册 中...',
    registerSuccess: '恭喜你，您的账号 {username} 注册成功！',
    code: '验证码',
    switchLoginPage: '使用已有账户登录',
    rule: {
      tenantId: {
        required: '请输入您的租户编号'
      },
      username: {
        required: '请输入您的账号',
        length: '用户账号长度必须介于 {min} 和 {max} 之间'
      },
      password: {
        required: '请输入您的密码',
        length: '用户密码长度必须介于 {min} 和 {max} 之间',
        pattern: '不能包含非法字符：{strings}'
      },
      code: {
        required: '请输入验证码'
      },
      confirmPassword: {
        required: '请再次输入您的密码',
        equalToPassword: '两次输入的密码不一致'
      }
    },
    error: {
      captchaInvalid: '验证码错误或已失效，请刷新后重试',
      userExists: '该用户名已存在，请更换后重试',
      tenantInvalid: '当前租户状态异常（不存在/停用/过期），请联系管理员'
    }
  },
  // 导航栏国际化
  navbar: {
    full: '全屏',
    language: '语言',
    dashboard: '首页',
    document: '项目文档',
    message: '消息',
    layoutSize: '布局大小',
    selectTenant: '选择租户',
    layoutSetting: '布局设置',
    personalCenter: '个人中心',
    logout: '退出登录'
  },
  // 首页国际化
  dashboard: {
    bannerTitle: '科研项目管理系统',
    bannerDesc: '聚焦项目申报、审批流转与在研管理，提供清晰、轻量、可执行的工作台。',
    quickAccessHeader: '快捷入口',
    recentItemsHeader: '近期事项',
    trendTitle: '趋势（立项数 / 预算执行额）',
    last6Months: '近6个月',
    last12Months: '近12个月',
    last24Months: '近24个月',
    loading: '加载中...',
    current: '当前',
    recentLoadFailed: '近期事项加载失败，请稍后重试',
    quickEntries: {
      applyProject: { title: '项目申报', desc: '创建与提交预/正式申报' },
      projectPortfolio: { title: '项目组合', desc: '在研与归档项目总览、里程碑与材料' },
      applyBudget: { title: '申报预算', desc: '同「项目申报」入口；立项前申报经费请在项目「编辑」弹窗的预算分区填写' },
      projectBudget: { title: '项目预算', desc: '立项在研后维护版本化预算与科目；可从侧栏「科研经费」进入并筛选项目' },
      budgetExecution: { title: '预算执行', desc: '立项在研后登记单笔执行流水；与「项目预算」科目对应' },
      budgetManage: { title: '经费看板', desc: '跨项目按月归集执行额、分析与导出；对应侧栏「经费管理 / 经费看板」' },
      applyPlan: { title: '申报计划', desc: '维护申报起止与计划状态；与「申报规则」类别/阶段保持一致' },
      applyRule: { title: '申报规则', desc: '维护预/正式申报字段校验；与「申报计划」时间窗及类别对齐' },
      orgUsers: { title: '组织与用户', desc: '维护部门与负责人' }
    },
    stats: {
      totalProjects: { label: '项目总数', tip: '含草稿/申报/在研' },
      pendingApproval: { label: '待审批项目', tip: '正式申报进入审批' },
      inProgress: { label: '在研项目', tip: '审批通过后进入在研' },
      newThisMonth: { label: '本月新增', tip: '统计口径可按部门扩展' },
      budgetExecutionTotal: { label: '预算执行总额', tip: '累计执行金额（元）' },
      achievementsTotal: { label: '成果总数', tip: '论文/专利/软著等' },
      milestonesTotal: { label: '里程碑总数', tip: '项目里程碑累计数量' },
      overdueMilestones: { label: '逾期里程碑', tip: '计划日期已过且未完成' }
    },
    chart: {
      legendInitiated: '立项数',
      legendBudgetExecution: '预算执行额',
      axisInitiated: '立项数',
      axisBudgetExecution: '预算执行额'
    }
  },
  /** 申报计划维护页（运营） */
  rpmApplyPlan: {
    navHint: {
      title: '与本系统其他页面的关系',
      body: '在此发布或调整计划后，「项目申报」中的提交窗口与可选计划将随之变化。请与「申报规则」中的类别、阶段校验保持一致，减少申报期被规则误拒。',
      linkProject: '去项目申报',
      linkRule: '去申报规则',
      linkPortfolio: '去项目组合'
    },
    search: {
      planName: '计划名称',
      planYear: '年度',
      planStatus: '计划状态',
      projectCategory: '项目类别',
      fuzzy: '模糊查询',
      all: '全部',
      search: '搜索',
      reset: '重置'
    },
    actions: { add: '新增', edit: '修改', delete: '删除' },
    table: {
      planName: '计划名称',
      planYear: '年度',
      planCode: '编号',
      category: '类别',
      status: '状态',
      applyWindow: '申报起止',
      canPreApply: '预申报',
      canFormalApply: '正式申报',
      actions: '操作',
      tipEdit: '修改',
      tipPublish: '发布',
      tipClose: '截止',
      tipDisable: '停用',
      tipReopenDraft: '恢复草稿',
      tipDelete: '删除',
      btnPublish: '发布',
      btnClose: '截止',
      btnDisable: '停用',
      btnReopenDraft: '恢复草稿'
    },
    form: {
      planName: '计划名称',
      planYear: '计划年度',
      planCode: '计划编号',
      planCodePh: '租户内唯一，可空',
      projectCategory: '项目类别',
      undertakingDept: '限定部门',
      undertakingDeptPh: '空表示全租户',
      selectPlaceholder: '请选择',
      planStatus: '计划状态',
      canPreApply: '允许预申报',
      canFormalApply: '允许正式申报',
      yes: '是',
      no: '否',
      applyStart: '申报开始',
      applyEnd: '申报截止',
      applyStartPh: '开始时间',
      applyEndPh: '截止时间',
      annualBudgetLimit: '年度预算上限',
      singleBudgetLimit: '单项目预算上限',
      guideContent: '申报指南',
      attachmentOssIds: '附件OSS ID',
      attachmentOssIdsPh: '多个 OSS ID 逗号分隔',
      remark: '备注'
    },
    dialog: { ok: '确定', cancel: '取消' },
    dialogTitle: { add: '新增申报计划', edit: '修改申报计划' },
    rules: {
      planName: '计划名称不能为空',
      planYear: '计划年度不能为空',
      projectCategory: '项目类别不能为空',
      applyStartTime: '申报开始时间不能为空',
      applyEndTime: '申报截止时间不能为空'
    },
    confirm: {
      delete: '是否确认删除选中的申报计划？',
      publish: '确认发布该申报计划？发布后项目可按窗口提交。',
      close: '确认截止该申报计划？截止后不再允许提交。',
      disable: '确认停用该申报计划？停用后不允许提交。',
      reopenDraft: '确认将该申报计划恢复为草稿？'
    },
    msg: {
      addOk: '新增成功',
      updateOk: '修改成功',
      deleteOk: '删除成功',
      published: '已发布',
      closed: '已截止',
      disabled: '已停用',
      draftRestored: '已恢复为草稿'
    }
  },
  /** 申报规则维护页（运营） */
  rpmApplyRule: {
    navHint: {
      title: '与本系统其他页面的关系',
      body: '规则在项目预申报、正式申报提交时执行。请对照「申报计划」的时间窗与适用类别维护，减少一线填报驳回。',
      linkProject: '去项目申报',
      linkPlan: '去申报计划',
      linkPortfolio: '去项目组合'
    },
    search: {
      ruleName: '规则名称',
      ruleCode: '规则编码',
      projectCategory: '项目类别',
      applyStage: '适用阶段',
      status: '状态',
      fuzzy: '模糊查询',
      all: '全部',
      search: '搜索',
      reset: '重置'
    },
    actions: { add: '新增', edit: '修改', delete: '删除' },
    table: {
      ruleCode: '规则编码',
      ruleName: '规则名称',
      category: '类别',
      stage: '阶段',
      fieldCode: '字段编码',
      checkType: '校验类型',
      checkExpr: '表达式',
      sortOrder: '排序',
      status: '状态',
      actions: '操作',
      tipEdit: '修改',
      tipDelete: '删除',
      emptyCell: '—'
    },
    form: {
      ruleCode: '规则编码',
      ruleName: '规则名称',
      projectCategories: '项目类别',
      applyStages: '适用阶段',
      fieldCode: '字段编码',
      fieldCodePh: '如 expected_target、total_budget_amount',
      checkType: '校验类型',
      checkExpr: '校验表达式',
      checkExprPh: '如 1~1000000、正则、枚举值等',
      errorMessage: '错误提示',
      sortOrder: '排序',
      status: '状态',
      remark: '备注',
      selectPlaceholder: '请选择'
    },
    dialog: { ok: '确定', cancel: '取消' },
    dialogTitle: { add: '新增申报规则', edit: '修改申报规则' },
    rules: {
      ruleCode: '规则编码不能为空',
      ruleName: '规则名称不能为空',
      projectCategories: '项目类别不能为空',
      applyStages: '适用阶段不能为空',
      fieldCode: '字段编码不能为空',
      checkType: '校验类型不能为空',
      errorMessage: '错误提示不能为空'
    },
    confirm: { delete: '是否确认删除选中的申报规则？' },
    msg: { addOk: '新增成功', updateOk: '修改成功', deleteOk: '删除成功' }
  },
  projectManage: {
    hero: {
      title: '项目组合管理 Project Portfolio',
      subtitle: '统一管理科研项目台账、进度与归档状态',
      refresh: '刷新数据'
    },
    fundingGuide: {
      title: '在研经费在哪里维护？',
      body: '本页用于在研/归档项目总览与档案类跳转（里程碑、留痕、材料）。需要维护「项目预算」版本与科目、登记单笔「预算执行」时，请从侧栏「科研经费」进入对应页面并筛选项目。跨项目按月归集、导出汇总请使用「经费管理 / 经费看板」。',
      linkBudget: '项目预算',
      linkBudgetExecution: '预算执行',
      linkDashboard: '经费看板'
    },
    metrics: {
      inProgress: { title: '在研项目', desc: '已通过申报，处于执行阶段' },
      archived: { title: '结题归档', desc: '历史项目沉淀与留痕追溯' },
      total: { title: '项目总量', desc: '当前筛选条件下统计' }
    },
    tableHeader: '项目列表',
    filters: {
      projectNo: { label: '项目编号', placeholder: '模糊查询' },
      projectName: { label: '项目名称', placeholder: '模糊查询' },
      projectCategory: { label: '项目类别', placeholder: '全部' },
      subjectAttribute: { label: '课题属性', placeholder: '全部属性' },
      undertakingDept: { label: '承担部门', placeholder: '请选择部门' },
      leader: { label: '负责人', placeholder: '全部负责人' },
      projectStatus: { label: '进度评估', placeholder: '全部状态' },
      approvePassTime: {
        label: '通过时间',
        rangeSeparator: '至',
        startPlaceholder: '开始',
        endPlaceholder: '结束'
      }
    },
    actions: { search: '搜索', reset: '重置' },
    viewMode: { table: '表格视图', card: '项目卡片' },
    tabs: { inProgress: '在研项目（已通过申报）', archived: '结题归档项目' },
    card: {
      empty: '暂无项目数据',
      category: '类别',
      subjectAttribute: '课题属性',
      leader: '负责人',
      dept: '承担部门',
      approvePassTime: '通过时间',
      metrics: {
        milestone: '里程碑',
        budgetExecution: '预算执行',
        achievement: '成果'
      }
    },
    tableColumns: {
      projectNo: '项目编号',
      projectName: '项目名称',
      category: '类别',
      leader: '负责人',
      undertakingDept: '承担部门',
      projectStatus: '项目状态',
      approvePassTime: '通过时间',
      actions: '操作'
    },
    tableActions: { detail: '详情', milestoneDetail: '进度里程碑', processTrace: '流程留痕', projectFile: '项目材料' },
    drawer: {
      title: '项目详细信息',
      actions: {
        milestoneDetail: '进度里程碑',
        processTrace: '流程留痕',
        statusLog: '变更履历',
        exportDetail: '导出详情',
        budgetManage: '经费看板',
        achievementCollection: '成果归集',
        changeRequest: '字段变更',
        statusRequest: '状态变更申请',
        budget: '项目预算',
        budgetItem: '预算明细',
        budgetExecution: '预算执行',
        projectMaterial: '项目材料'
      },
      metrics: {
        milestones: { title: '里程碑（已完成/总数）' },
        budgetExecution: { title: '预算执行（笔数/金额）' },
        achievements: { title: '成果登记' }
      },
      sections: {
        baseInfo: '基础信息',
        closureInfo: '结题信息',
        members: '项目组主要成员',
        latestMilestones: '最近里程碑（5条）',
        latestBudgetExecutions: '最近预算执行（5条）',
        latestAchievements: '最近成果登记（5条）'
      },
      labels: {
        projectNo: '项目编号',
        projectName: '项目名称',
        projectCategory: '项目类别',
        projectStatus: '项目状态',
        leader: '负责人',
        undertakingDept: '承担部门',
        planStartDate: '计划开始',
        planEndDate: '计划结束',
        totalBudgetAmount: '预算总额(元)',
        approvePassTime: '审批通过时间',
        researchSummary: '研究摘要',
        backgroundNecessity: '研究背景、必要性',
        researchFoundation: '研究基础及条件',
        progressPlan: '项目进度安排',
        expectedTarget: '预期目标',
        technicalRoute: '技术路线',
        innovationPoints: '创新点',
        expectedBenefits: '效益与应用',
        keywords: '关键词',
        remark: '备注',
        closureSummary: '结题说明',
        acceptanceResult: '验收结论',
        acceptanceDate: '验收日期',
        archiveTime: '归档时间',
        archiveUserName: '归档人'
      },
      memberColumns: {
        name: '姓名',
        gender: '性别',
        age: '年龄',
        education: '学历',
        major: '专业',
        title: '职称',
        position: '职务',
        projectRole: '在项目中作用'
      },
      latestMilestones: {
        columns: {
          name: '名称',
          status: '状态',
          planDate: '计划日期',
          actualDate: '实际日期'
        }
      },
      latestBudgetExecutions: {
        columns: {
          occurDate: '发生日期',
          amount: '金额',
          voucherNo: '凭证号',
          summary: '摘要'
        }
      },
      latestAchievements: {
        columns: {
          title: '成果名称',
          type: '类型',
          publishDate: '发布日期',
          publishOrg: '发布单位'
        }
      }
    },
    statusLogDialog: {
      title: '项目变更履历（结构化留痕）',
      actions: { exportExcel: '导出 Excel' },
      tableColumns: {
        operateTime: '操作时间',
        changeType: '变更类型',
        fieldCode: '字段',
        beforeValue: '变更前',
        afterValue: '变更后',
        changeReason: '说明',
        operatorNickName: '操作人'
      }
    }
  },
  projectApply: {
    labels: {
      projectName: '项目名称',
      projectNo: '项目编号',
      projectCategory: '项目类别',
      subjectAttribute: '课题属性',
      applyStatus: '申报阶段',
      projectStatus: '项目状态',
      undertakingDept: '承担部门'
    },
    placeholders: {
      fuzzyQuery: '模糊查询',
      projectNoFuzzy: '模糊查询（审批通过后生成）',
      all: '全部',
      selectDept: '选择部门'
    },
    actions: {
      search: '搜索',
      reset: '重置',
      export: '导出',
      addDraft: '新增草稿',
      edit: '修改',
      delete: '删除',
      submitPre: '预申报',
      submitFormal: '正式申报'
    },
    fundingGuide: {
      title: '经费入口说明',
      body: '本页用于「项目申报」与阶段跟踪。立项前的申报经费请在「编辑」弹窗内的预算分区填写。立项在研后维护版本化预算、登记执行，请从侧栏「科研经费」进入，或点击下方快捷入口。跨项目按月归集与导出汇总表请打开「经费看板」。具备菜单权限时，可通过下方「申报计划」「申报规则」维护申报窗口与校验。',
      linkPortfolio: '项目组合',
      linkBudget: '项目预算',
      linkBudgetExecution: '预算执行',
      linkDashboard: '经费看板',
      linkApplyPlan: '申报计划',
      linkApplyRule: '申报规则'
    },
    tableColumns: {
      projectNo: '项目编号',
      projectName: '项目名称',
      category: '类别',
      subjectAttribute: '课题属性',
      applyStatus: '申报阶段',
      projectStatus: '项目状态',
      leader: '负责人',
      applicantName: '申报人',
      undertakingDept: '承担部门',
      totalBudget: '预算(元)',
      createTime: '创建时间',
      actions: '操作'
    },
    form: {
      projectName: { label: '项目名称', placeholder: '项目名称' },
      projectCategory: { label: '项目类别', placeholder: '请选择', otherOption: '其他', otherHelp: '选择「其他」时，可查看全部已发布申报计划' },
      subjectAttribute: { label: '课题属性', placeholder: '请选择课题属性' },
      reportingUnit: { label: '填报单位', placeholder: '如：技术创新中心（可与承担部门名称不同）' },
      applyFillDate: { label: '填报日期', placeholder: '申报表落款日期' },
      applicantName: { label: '申报人', placeholder: '默认当前登录用户，可修改' },
      applyAttachment: { label: '申报附件', help: '可上传佐证材料、补充说明等（与项目材料模块独立存储）' },
      plan: {
        label: '申报计划',
        placeholder: '请选择已发布的申报计划（提交预/正式申报前必选）',
        optionLabel: '{planName}（{planYear}年 · {projectCategory}类）'
      },
      undertakingDept: { label: '承担部门', placeholder: '选择承担部门' },
      leaderUserId: { label: '项目负责人', placeholder: '先选部门再选负责人' },
      planStartDate: { label: '计划开始', placeholder: '计划起止-始' },
      planEndDate: { label: '计划结束', placeholder: '计划起止-止' },
      totalBudgetAmount: { label: '项目总经费(万元)', help: '由下方「费用预算表」支出类科目汇总（不含专项拨款）' },
      appliedBudgetAmount: { label: '申请经费(万元)', help: '= 项目总经费（万元）+ 专项拨款合计（万元），与封面「申请经费」一致' },
      keywords: { label: '关键词', placeholder: '技术关键词、业务模块等（逗号分隔，可选）' },
      backgroundNecessity: { label: '主要目的、意义和必要性', placeholder: '项目背景与必要性、市场需求、转化前景及对产业带动等' },
      researchFoundation: { label: '研究工作基础及条件', placeholder: '现有技术与工作基础、已具备条件、已有成果、是否有载体等' },
      progressPlan: { label: '项目进度安排', placeholder: '按阶段说明时间节点与主要任务（可与计划起止一致展开）' },
      expectedTarget: { label: '研究目标', placeholder: '总体目标、具体成果形态、知识产权等' },
      researchSummary: { label: '主要研究开发内容', placeholder: '研究开发的具体内容及其要点，可分条描述' },
      innovationPoints: { label: '创新点及拟解决的关键技术问题', placeholder: '主要技术特点、创新点、拟解决的关键技术问题' },
      technicalRoute: { label: '研究方法与技术路线', placeholder: '研究方法、工艺技术路线、实施方案等' },
      expectedBenefits: { label: '预期效益与应用', placeholder: '预期的经济、社会效益分析及成果应用、产业化衔接情况' },
      remark: { label: '其他说明', placeholder: '选填' },
      members: {
        divider: '项目组主要成员（一般≤5 人，高难项目 5～10 人）',
        addButton: '新增成员',
        columns: {
          name: '姓名',
          gender: '性别',
          age: '年龄',
          education: '学历',
          major: '专业',
          title: '职称',
          position: '职务',
          projectRole: '在项目中作用',
          actions: '操作'
        },
        placeholders: {
          name: '姓名',
          gender: '性别',
          education: '本科/硕士/博士',
          major: '专业',
          title: '职称',
          position: '职务',
          projectRole: '如：项目总负责/综合研究'
        },
        gender: { male: '男', female: '女' },
        educationOptions: {
          highSchool: '高中',
          vocational: '职高/中专',
          associate: '专科',
          bachelor: '本科',
          master: '硕士',
          doctor: '博士',
          other: '其他'
        }
      }
    },
    budget: {
      divider: '科研项目费用预算表',
      descriptionHtml:
        '按「大类」分区：开关可关闭整类（金额清零）；多选下拉勾选「要填报的预算小项」（含「其他」行），未选时展示该块全部行；「其他」行可修改费用项目名称。',
      exportButton: '导出预算表（Excel）',
      switch: { activeText: '填报本类', inactiveText: '不填报' },
      childSelect: { placeholder: '多选预算小项（不选则展示本类全部）' },
      tableColumns: {
        index: '序号',
        subject: '费用项目',
        amountWan: '预算额(万元)',
        remark: '预算依据'
      },
      placeholders: { optional: '选填' },
      summary: {
        expenseTotalPrefix: '支出费用合计（万元，不含专项拨款）：',
        specialGrantTotalPrefix: '专项拨款合计（万元）：',
        appliedBudgetTotalPrefix: '申请经费合计（万元）：',
        correspondsTo: '；对应',
        yuanSuffix: ' 元'
      }
    },
    dialog: {
      confirm: '确 定',
      cancel: '取 消',
      titleDraft: '科技研发项目申报（草稿）',
      titleFormal: '科技研发项目申报'
    },
    validation: {
      budgetTotalRequired: '预算总额不能为空',
      budgetTotalPositive: '预算总额必须大于 0',
      planEndAfterStart: '计划结束日期不能早于计划开始日期',
      projectNameRequired: '项目名称不能为空',
      projectCategoryRequired: '项目类别不能为空',
      subjectAttributeRequired: '课题属性不能为空',
      reportingUnitRequired: '请填写报批单位/填报单位',
      undertakingDeptRequired: '承担部门不能为空',
      leaderRequired: '负责人不能为空',
      planStartDateRequired: '计划开始日期不能为空',
      planEndDateRequired: '计划结束日期不能为空',
      backgroundNecessityRequired: '请填写主要目的、意义和必要性',
      researchFoundationRequired: '请填写研究工作基础及条件',
      progressPlanRequired: '请填写项目进度安排',
      expectedTargetRequired: '请填写研究目标',
      researchSummaryRequired: '请填写主要研究开发内容',
      innovationPointsRequired: '请填写创新点及关键技术问题',
      technicalRouteRequired: '请填写研究方法与技术路线',
      expectedBenefitsRequired: '请填写预期效益与应用'
    },
    modal: {
      exportBudgetWarning: '请先保存项目后再导出预算表',
      success: {
        modify: '修改成功',
        add: '新增成功',
        delete: '删除成功',
        submitPre: '已提交预申报',
        submitFormal: '已提交正式申报'
      },
      confirm: {
        deleteSelected: '是否确认删除选中的项目？',
        submitPre: '确认将「{projectName}」从草稿提交为预申报？',
        submitFormal: '确认将「{projectName}」提交正式申报？提交后将进入立项审批状态。'
      }
    }
  },
  /** 工作流 · 科研统一办理页（/workflow/rpmFlow/handle/index） */
  rpmWorkflowHandle: {
    titles: {
      projectApproval: '立项审批 · 项目概要',
      statusRequest: '项目状态变更申请',
      projectChange: '项目变更申请',
      generic: '科研流程办理'
    },
    labels: {
      flowCode: '流程编码',
      businessId: '业务主键',
      statusFrom: '状态变更（自）',
      statusTo: '状态变更（至）',
      applyReason: '申请理由',
      changeTitle: '变更标题',
      changeContent: '变更说明',
      projectNo: '项目编号',
      projectName: '项目名称',
      applyStatus: '申报阶段',
      lifecycle: '生命周期',
      leader: '负责人',
      undertakingDept: '承担部门',
      totalBudgetYuan: '总经费(元)',
      appliedBudgetYuan: '申请经费(元)',
      diffField: '变更字段',
      diffBefore: '变更前',
      diffAfter: '变更后'
    },
    sections: {
      projectExtra: '立项补充说明',
      projectExtraCollapse: '展开查看研究内容简介 / 必要性 / 预期目标（办理参考）',
      statusAttachments: '状态变更附件',
      changeSnapshots: '变更快照（JSON 已尝试格式化）',
      changeDiffTitle: '快照差异（仅展示发生变化的字段）',
      snapshotBefore: '变更前快照',
      snapshotAfter: '变更后快照'
    },
    formLabels: {
      researchSummary: '研究内容简介',
      backgroundNecessity: '研究必要性',
      expectedTarget: '预期目标'
    },
    diffFields: {
      leaderUserId: '负责人',
      undertakingDeptId: '承担部门',
      planEndDate: '计划截止日期',
      totalBudgetAmount: '预算总额',
      progressPlan: '任务安排'
    },
    taskBanner: {
      flowFallback: '流程',
      nodeFallback: '当前节点',
      titlePrefix: '标题：',
      codePrefix: '单号：'
    },
    errors: {
      missingBusinessId: '缺少业务主键参数 id',
      cannotResolveFlow: '无法解析流程编码（请从待办进入或确保 URL 含 flowCode）',
      statusRequestNoProject: '状态变更申请缺少 projectId',
      changeNoProject: '变更申请缺少 projectId',
      unsupportedFlow: '暂不支持的流程类型：{code}，请在流程设计器中为节点配置专用表单路径',
      loadFailed: '加载业务数据失败',
      missingTaskId: '缺少任务 taskId，无法打开审批'
    },
    empty: '—'
  },
  /** 审批管理（项目立项等） */
  rpmApproval: {
    pageGuide: {
      title: '正式申报办理路径说明',
      line1:
        '「办理渠道」为流程中心（待办）时：请在「我的任务 → 我的待办」中打开 flowCode=rpm_project_approval 的任务办理；本页「审批」通常不再作为主路径。',
      line2: '「办理渠道」为审批管理页时：科研管理员可优先在本页使用「审批」办理；流程恢复后也可切换为待办路径。',
      linkTodo: '打开立项审批待办列表'
    },
    alerts: {
      gotoTodo: '该项目已发起立项工作流，请到「我的任务 → 我的待办」办理；超级管理员仍可使用本页「审批」兜底。',
      adminFallback: '已关联流程实例，建议优先在流程中心办理；当前账号可使用本页兜底审批。',
      manualFormalNoFlow:
        '当前未关联立项流程实例（流程未发布、起流失败或已自动降级）。科研管理员可在本页使用「审批」直接办理正式申报；流程恢复后也可改为待办路径办理。'
    },
    drawer: { detailTitle: '审批详情', historyTitle: '审批记录' },
    table: {
      projectNo: '项目编号',
      projectName: '项目名称',
      applyStatus: '申报阶段',
      approveStatus: '审批状态',
      flowStarted: '立项流程',
      flowStartedYes: '已发起',
      flowNotStarted: '未发起',
      leader: '负责人',
      undertakingDept: '承担部门',
      submitTime: '提交时间',
      approvalTime: '审批时间',
      actions: '操作',
      detail: '详情',
      history: '审批记录',
      approve: '审批',
      gotoTodo: '去待办',
      historyTime: '时间',
      historyStage: '阶段',
      historyResult: '结果',
      historyOperator: '办理人',
      historyOpinion: '意见摘要',
      approvalChannel: '办理渠道',
      workflowLinked: '已关联实例'
    },
    search: {
      projectName: '项目名称',
      fuzzy: '模糊查询',
      applyStatus: '申报阶段',
      approveStatus: '审批状态',
      all: '全部',
      search: '搜索',
      reset: '重置'
    },
    detail: {
      projectNo: '项目编号',
      projectName: '项目名称',
      applyStatus: '申报阶段',
      projectStatus: '项目状态',
      approveStatus: '审批状态',
      flowInstanceId: '流程实例ID',
      formalFlowCode: '立项流程编码',
      formalApprovalChannel: '办理渠道（后端）',
      formalWorkflowLinked: '已关联工作流实例',
      leader: '负责人',
      undertakingDept: '承担部门',
      opinion: '综合审批意见',
      unitOpinion: '申报单位意见',
      committeeOpinion: '科技创新委员会（专家组）意见',
      committeeDirectorOpinion: '科技创新委员会主任意见',
      remark: '备注'
    },
    form: {
      approveResult: '审批结果',
      pass: '通过',
      reject: '驳回',
      unitOpinion: '申报单位意见',
      committeeOpinion: '科技创新委员会（专家组）意见',
      committeeDirectorOpinion: '科技创新委员会主任意见',
      generalRemark: '通用备注',
      confirm: '确 定',
      cancel: '取 消'
    },
    formalFlowCodeValue: 'rpm_project_approval',
    channel: {
      flowCenter: '流程中心（待办）',
      approvalPage: '审批管理页',
      na: '不适用'
    },
    formalLinked: { yes: '是', no: '否' },
    dialog: { approveTitle: '审批办理', approveTitleWithProject: '审批办理 - {name}' },
    approveStatus: { pending: '待审批', approved: '已通过', rejected: '已驳回' },
    stage: { preApply: '预申报', formalApply: '正式申报' },
    result: { pass: '通过', reject: '驳回', pending: '待处理' },
    validation: { approveResultRequired: '请选择审批结果' },
    msg: { submitSuccess: '审批提交成功' },
    dash: '-'
  },
  /** 工作流 · 我的待办 */
  workflowTaskWait: {
    selectApplicant: '选择申请人',
    rpmApprovalFlowHint: '当前为立项审批待办视图（flowCode=rpm_project_approval）。若列表为空，请返回「审批管理」核对办理渠道或流程发布状态。',
    goApprovalManage: '前往审批管理',
    scopeHintMineOnly: '当前账号仅可查看本人待办；如需查看全部任务，请联系管理员分配 workflow:task:monitor 权限。',
    scopeHintWithMonitor: '当前账号已具备任务监控权限，可在「仅本人/全部任务」之间切换排查审批分流问题。',
    taskName: '任务名称',
    taskNamePh: '请输入任务名称',
    flowName: '流程定义名称',
    flowNamePh: '请输入流程定义名称',
    flowCode: '流程定义编码',
    flowCodePh: '请输入流程定义编码',
    scopeLabel: '任务范围',
    scopeMine: '仅本人',
    scopeAll: '全部任务',
    search: '搜索',
    reset: '重置',
    index: '序号',
    businessCode: '业务编码',
    businessTitle: '业务标题',
    categoryName: '流程分类',
    applicant: '申请人',
    assignee: '办理人',
    assigneeNone: '无',
    flowStatus: '流程状态',
    createTime: '创建时间',
    actions: '操作',
    handle: '办理',
    version: '版本号',
    flowTaskStatus: '任务状态',
    view: '查看',
    modifyAssignee: '修改办理人',
    urge: '催办',
    tabWaiting: '待办任务',
    tabFinished: '已办任务',
    processMeddle: '流程干预',
    formPathMissing: '该任务未配置审批表单路径（formPath），请联系管理员在流程定义中维护或确认流程编码为 rpm_* 以使用科研统一办理页',
    confirmSubmit: '是否确认提交？',
    operationSuccess: '操作成功',
    selectUserRequired: '请选择用户！'
  },
  /** 工作流 · 我发起的 */
  workflowMyDocument: {
    categoryFilterPh: '请输入流程分类名',
    instanceState: '状态',
    active: '激活',
    suspended: '挂起',
    flowStatus: '流程状态',
    startTime: '启动时间',
    edit: '编辑',
    delete: '删除',
    revoke: '撤销',
    confirmDelete: '是否确认删除？',
    deleteSuccess: '删除成功',
    confirmRevoke: '是否确认撤销当前单据？',
    revokeSuccess: '撤销成功',
    revokeMessage: '申请人撤销流程！'
  },
  /** 工作流 · 流程实例（监控） */
  workflowProcessInstance: {
    tabRunning: '运行中',
    tabFinished: '已完成',
    endTime: '结束时间',
    invalidate: '作废',
    invalidateReasonPh: '请输入作废原因',
    popoverCancel: '取消',
    popoverConfirm: '确认',
    variables: '变量',
    dialogVariablesTitle: '流程变量',
    varFlowNamePrefix: '流程定义名称：',
    variableKey: '变量KEY',
    variableKeyPh: '请输入变量KEY',
    variableValue: '变量值',
    variableValuePh: '请输入变量值',
    validationKeyRequired: '请输入KEY',
    validationValueRequired: '请输入变量值',
    dialogProcessDefinition: '流程定义',
    identifierKey: '标识Key',
    deployTime: '部署时间',
    confirmInvalidate: '是否确认作废？'
  },
  /** 工作流 · 流程定义 */
  workflowProcessDefinition: {
    add: '添加',
    edit: '修改',
    delete: '删除',
    deployFile: '部署流程文件',
    export: '导出',
    tabPublished: '已发布',
    tabUnpublished: '未发布',
    activityStatus: '激活状态',
    publishStatus: '发布状态',
    tagUnpublished: '未发布',
    tagPublished: '已发布',
    tagInvalid: '失效',
    deleteFlow: '删除流程',
    copyFlow: '复制流程',
    designFlow: '流程设计',
    viewFlow: '查看流程',
    publishFlow: '发布流程',
    deployCategoryLabel: '请选择部署流程分类：',
    uploadClickJson: '点击上传，选择JSON流程文件',
    uploadJsonOnly: '仅支持json格式文件',
    uploadPsNote: 'PS:如若部署请部署从本项目模型管理导出的数据',
    formCategory: '流程类别',
    formFlowCode: '流程编码',
    formFlowCodePh: '请输入流程编码',
    formFlowName: '流程名称',
    formFlowNamePh: '请输入流程名称',
    designerMode: '设计器模式',
    designerClassic: '经典模式',
    designerMimic: '仿钉钉模式',
    processConfig: '流程配置',
    autoPassNext: '下一节点执行人是当前任务处理人自动审批',
    dynamicForm: '是否动态表单',
    yes: '是',
    no: '否',
    formPath: '表单路径',
    formPathPh: '请输入表单路径',
    dialogCancel: '取消',
    dialogSave: '保存',
    dialogDeployTitle: '部署流程文件',
    dialogAddTitle: '新增流程',
    dialogEditTitle: '修改流程',
    validationCategory: '分类名称不能为空',
    validationFlowName: '流程定义名称不能为空',
    validationFormCustom: '请选择是否动态表单',
    validationModelValue: '设计器模式不能为空',
    validationFlowCode: '流程定义编码不能为空',
    deleteConfirm: '是否确认删除流程定义编码为【{codes}】的数据项？',
    publishConfirm: '是否确认发布流程定义编码为【{code}】版本为【{version}】的数据项？，发布后会将已发布流程定义改为失效！',
    suspendConfirm: '暂停后，此流程下的所有任务都不允许往后流转，您确定挂起【{name}】吗？',
    activateConfirm: '启动后，此流程下的所有任务都允许往后流转，您确定激活【{name}】吗？',
    errRootCategory: '顶级节点不可作为分类！',
    errSelectCategory: '请选择左侧要上传的分类！',
    deploySuccess: '部署成功',
    publishSuccess: '发布成功',
    hint: '提示',
    copyConfirm: '是否确认复制【{code}】版本为【{version}】的流程定义！',
    msgBoxConfirm: '确认',
    msgBoxCancel: '取消'
  },
  /** 工作流 · 流程分类 */
  workflowCategory: {
    categoryName: '分类名称',
    categoryNamePh: '请输入分类名称',
    expandCollapse: '展开/折叠',
    displayOrder: '显示顺序',
    createTime: '创建时间',
    parentCategory: '上级分类',
    parentCategoryPh: '请选择上级分类',
    sort: '排序',
    tooltipEdit: '修改',
    tooltipAdd: '新增',
    tooltipDelete: '删除',
    dialogAdd: '添加流程分类',
    dialogEdit: '修改流程分类',
    validationCategoryId: '流程分类ID不能为空',
    validationParent: '请选择上级分类',
    validationName: '请输入分类名称',
    deleteConfirm: '是否确认删除"{name}"的分类？'
  },
  /** 工作流 · SpEL 组件 */
  workflowSpel: {
    componentName: '组件名称',
    componentNamePh: '请输入组件名称',
    methodName: '方法名',
    methodNamePh: '请输入方法名',
    methodNameCol: '方法名称',
    paramNames: '参数名称',
    spelExpr: 'SPEL表达式',
    remark: '备注',
    remarkPh: '请输入备注',
    tipComponentBean: '注册到Spring容器中的组件名，如：spelRuleComponent',
    tipMethodName: '组件中的方法名称，如：selectDeptLeaderById',
    tipMethodParams: "方法参数，如：deptId, 多个使用 ',' 分隔，单参数变量仅支持单个方法参数",
    methodParams: '方法参数',
    methodParamsPh: '请输入方法参数',
    previewExample: '例如：#{@组件名.方法名(#方法参数)} 或 ${方法参数}',
    fillComponentMethod: '请填写组件名称和方法名',
    statusNormal: '正常',
    statusDisabled: '停用',
    dialogAdd: '添加流程spel表达式定义',
    dialogEdit: '修改流程spel表达式定义',
    validationStatus: '状态不能为空',
    deleteConfirm: '是否确认删除流程spel表达式定义编号为"{id}"的数据项？'
  },
  /** 工作流 · 请假示例 */
  workflowLeave: {
    leaveDays: '请假天数',
    leaveDaysPh: '请输入请假天数',
    rangeTo: '至',
    export: '导出',
    leaveType: '请假类型',
    startTime: '开始时间',
    endTime: '结束时间',
    leaveReason: '请假原因',
    typePersonal: '事假',
    typeCompensatory: '调休',
    typeSick: '病假',
    typeMarriage: '婚假',
    flowOrdinary: '请假申请-普通',
    flowExclusive: '请假申请-排他网关',
    flowParallel: '请假申请-并行网关',
    flowCountersign: '请假申请-会签',
    flowParallelCountersign: '请假申请-并行会签网关',
    flowMixed: '请假申请-排他并行会签',
    formFlowCode: '流程定义',
    formFlowCodePh: '选择流程定义',
    leaveTypePh: '请选择请假类型',
    leaveTime: '请假时间',
    leaveTimeStartPh: '开始时间',
    leaveTimeEndPh: '结束时间',
    remarkPh: '请输入请假原因',
    validationId: '主键不能为空',
    validationLeaveType: '请假类型不能为空',
    validationLeaveTime: '请假时间不能为空',
    validationLeaveDays: '请假天数不能为空',
    errLeaveTimeRequired: '请假时间不能为空',
    draftSaved: '暂存成功',
    businessTitle: '请假申请',
    deleteConfirm: '是否确认删除请假编号为"{id}"的数据项？'
  },
  /** 工作流 · 流程办理公共组件（submitVerify / 干预 / 审批记录等） */
  workflowProcessComponents: {
    messageNotify: '消息提醒',
    siteMail: '站内信',
    email: '邮件',
    sms: '短信',
    attachment: '附件',
    copyTo: '抄送',
    nextApprovers: '下一步审批人',
    nodeBracket: '【{name}】：',
    selectApproverPh: '请选择审批人',
    choose: '选择',
    approvalComment: '审批意见',
    submit: '提交',
    delegate: '委托',
    transfer: '转办',
    addSign: '加签',
    subSign: '减签',
    terminate: '终止',
    back: '退回',
    rejectTitle: '驳回',
    rejectNode: '驳回节点',
    selectPh: '请选择',
    removeSignTitle: '减签人员',
    deleteRow: '删除',
    approvalRecordTitle: '审批记录',
    tabFlowChart: '流程图',
    tabApprovalInfo: '审批信息',
    runDuration: '运行时长',
    attachmentBtn: '附件',
    attachmentName: '附件名称',
    download: '下载',
    processIntervention: '流程干预',
    descNodeCode: '节点编码',
    descInstanceId: '流程实例ID',
    descVersion: '版本号',
    descBusinessId: '业务ID',
    descStartTime: '开始时间',
    confirmBackApplicant: '是否确认驳回到申请人？',
    selectApproverWarn: '请选择审批人！',
    selectUserWarn: '请选择用户！',
    confirmTerminate: '是否确认终止？',
    noSelectableUser: '没有可选择的人员，请联系管理员！',
    msgTypeRequired: '请选择消息提醒',
    msgContent: '消息内容',
    msgContentRequired: '请输入消息内容',
    draft: '暂存',
    submitForm: '提交',
    approve: '审批',
    flowProgress: '流程进度',
    backNav: '返回'
  },
  /** RPM · 列表页公共文案 */
  rpmCommon: {
    filterProjectOptional: '筛选项目（可选，不选显示权限内全部）',
    ownerProject: '所属项目',
    validationProjectRequired: '请选择所属项目'
  },
  /** RPM · 项目状态变更申请页 */
  rpmStatusRequest: {
    title: '项目状态变更申请',
    projectPlaceholder: '选择项目（非草稿、非结题/归档；目标状态不可选筹备/立项审批中）',
    alert:
      '非草稿且未结题/归档的项目均可发起（含筹备、立项审批中、变更审批中等）。目标状态不可选「筹备」「立项审批中」。每次仅可有一条待审批申请；审批由科研管理员办理，通过后写入项目状态履历。',
    portfolioOverviewHint:
      '未选项目时列表为跨项目状态变更申请汇总（权限内、与上方项目下拉一致范围）；筛选项目后列表聚焦该项目。可与「流程留痕」对照查看状态与审批记录。',
    goProjectManage: '去项目管理',
    goProcessTrace: '去流程留痕',
    submitApply: '提交申请',
    emptySelectProject: '请先选择项目',
    targetStatus: '目标状态',
    fromStatus: '原状态快照',
    applyReason: '申请说明',
    requestStatus: '申请状态',
    statusSubmitted: '待审批',
    statusApproved: '已通过',
    statusRejected: '已驳回',
    submitTime: '提交时间',
    actions: '操作',
    submitDialogTitle: '提交状态变更申请',
    targetStatusPlaceholder: '选择与当前状态匹配的目标（不含筹备/立项审批中）',
    approveDialogTitle: '状态变更审批',
    conclusion: '结论',
    pass: '通过',
    reject: '驳回',
    approveRemark: '审批意见',
    validationTargetStatus: '请选择目标状态',
    validationApplyReason: '请填写申请说明',
    submitSuccess: '提交成功',
    approveSuccess: '已处理'
  },
  /** RPM · 项目进度与里程碑 */
  rpmMilestone: {
    title: '项目进度与里程碑',
    projectPlaceholder: '选择项目',
    detailPage: '本项目进度详情页',
    alert: '用于过程留痕：在研阶段可登记报告、中期检查、结题材料等节点；项目结题或归档后仍可补充、修正里程碑记录，便于后续补档与检索。',
    portfolioOverviewHint:
      '未选项目时列表为跨项目汇总（权限内在研模块可读范围）；筛选项目后可查看顶部进度概览，并使用「本项目进度详情页」进入单项目里程碑详情与结题相关入口。',
    goPeriodRecord: '去月度 / 阶段填报',
    goProjectManage: '去项目管理',
    overviewTitle: '进度概览',
    totalNodes: '节点总数',
    completed: '已完成',
    overdue: '逾期(未完成)',
    finalClosureCompleted: '结题类节点已完成',
    yes: '是',
    no: '否',
    name: '名称',
    namePlaceholder: '模糊',
    nodeType: '节点类型',
    reportPeriod: '报告周期',
    reportPeriodPlaceholder: '如 2024-03',
    status: '状态',
    emptySelectProject: '请先选择项目',
    nameColumn: '里程碑/材料名称',
    planDate: '计划日期',
    actualDate: '实际日期',
    material: '材料',
    externalLink: '外链',
    dialogAdd: '新增进度记录',
    dialogEdit: '修改进度记录',
    nodeTypePlaceholder: '可选，便于归类检索',
    nameInputPlaceholder: '如：2024年3月月度科研报告、中期验收意见表',
    reportPeriodTerm: '报告周期/期次',
    reportPeriodInputPlaceholder: '如：2024-03、2024-W12、2024年上半年',
    description: '描述',
    descriptionPlaceholder: '主要内容、提交对象、批复情况等',
    planDatePlaceholder: '计划提交或计划节点日期',
    actualDatePlaceholder: '状态为「已完成」时填写',
    completionNote: '完成说明',
    documentUrl: '文档外链',
    documentUrlPlaceholder: '可填网盘、/wiki、制度库等链接',
    sortOrder: '排序',
    validationNameRequired: '名称不能为空',
    validationUrlMax: '外链长度不能超过 500',
    addSuccess: '新增成功',
    updateSuccess: '修改成功',
    deleteSuccess: '删除成功',
    deleteConfirm: '是否确认删除？'
  },
  /** RPM · 项目里程碑详情页 */
  rpmMilestoneDetail: {
    missingProjectId: '缺少项目参数 projectId，请从「项目管理」或「项目里程碑」入口进入',
    missingProjectIdHint:
      '本页按项目展示里程碑记录与结题相关入口。请在地址栏携带 ?projectId=项目主键，或从「项目管理」组合列表进入某项目，或在「项目进度与里程碑」中选中项目后打开「本项目进度详情页」。',
    goMilestoneList: '去项目进度与里程碑',
    backProjectManage: '返回项目管理',
    editMilestones: '维护里程碑记录',
    projectBasicInfo: '项目基本信息',
    planPeriod: '计划周期',
    approvePassTime: '审批通过',
    milestoneRecords: '里程碑与进度记录',
    has: '有',
    closureTitle: '结题申请（项目完结）',
    beforeApplyConfirm: '申请前请确认',
    closureRule1: '已在「项目里程碑」中登记并完成全部里程碑（状态均为「已完成」）。',
    closureRule2: '至少有一条「结题/验收报告」类且已完成的里程碑记录。',
    closureRule3: '成果登记不为空，且预算执行总额不超过项目预算。',
    closureRule4: '已在「项目材料」中上传验收资料清单与科技查新报告（各至少 1 份）。',
    applyClosure: '申请项目完结（结题）',
    afterClosureNote: '结题后说明',
    afterClosureStatusDesc: '该项目已非「在研」，仅可查阅里程碑记录；如需调整请走管理流程。',
    recordDetailTitle: '里程碑记录详情',
    noAttachment: '无附件',
    hintNeedFinalClosureMilestone: '当前尚未检测到已完成的「结题/验收报告」类里程碑，请先补充。',
    missingProjectIdFromMilestone: '缺少项目参数，请从「项目里程碑」入口进入',
    hintNeedMilestoneAndMaterials: '当前尚未满足结题前置条件（结题/验收里程碑 与 项目材料）。请先补充。',
    missingDocTypes: '结题前请先在「项目材料类型」中配置：{codes}（或先执行补数脚本后重试）',
    missingUploadedMaterials: '当前尚未检测到项目材料中上传：{labels}（各至少 1 份）',
    confirmClosureHtml:
      '确认发起<strong>项目完结（结题）</strong>？提交后系统将校验里程碑、成果、预算及<strong>项目材料</strong>（验收资料清单、科技查新报告各至少 1 份），通过后项目将标记为已完结。',
    closureSubmitSuccess: '结题申请已提交，项目已完结'
  },
  /** RPM · 项目预算 */
  rpmBudget: {
    title: '项目预算',
    projectPlaceholder: '选择在研项目',
    overviewTitle: '经费总览',
    selectedVersion: '选用版本',
    versionPrefix: 'v',
    budgetStatus: '预算状态',
    totalAmountYuan: '预算总额(元)',
    itemAmountSumYuan: '明细合计(元)',
    executedAmountYuan: '已执行(元)',
    executionRate: '执行率',
    exportCollection: '导出归集',
    emptySelectProject: '请先选择在研项目',
    versionNo: '版本号',
    budgetName: '预算名称',
    totalAmountYuanShort: '总额(元)',
    dialogAdd: '新增预算',
    dialogEdit: '修改预算',
    validationBudgetNameRequired: '预算名称不能为空',
    goBudgetManage: '去经费看板',
    goProjectBudget: '去项目预算'
  },
  /** RPM · 项目预算明细 */
  rpmBudgetItem: {
    title: '预算明细 · 科研项目费用预算表',
    budgetVersionPlaceholder: '选择预算版本',
    saveBudgetTable: '保存预算表',
    emptySelectProjectAndBudget: '请先选择项目与预算主表',
    portfolioBrowseTitle: '近期预算版本（跨项目，可选中后进入明细编辑）',
    portfolioBrowseEmpty: '暂无可展示的近期预算版本。可先在「项目预算」中维护版本，或筛选具体项目后编辑明细表。',
    openItemEditor: '维护明细',
    descriptionHtml:
      '预算额以「万元」录入（与「项目申报表」一致）；按大类分区可关闭整类（清零），或通过「多选」勾选要填报的预算小项（含「其他」行），不选则展示该块全部行；「其他」行可修改费用项目名称。大类行由小类自动汇总，不可手填。保存后主表「预算总额」为「支出费用合计（元）」（不含专项拨款 I 行、不含大类汇总行）。',
    enableMajor: '填报本类',
    disableMajor: '不填报',
    childSelectPlaceholder: '多选预算小项（不选则展示本类全部）',
    index: '序号',
    subjectName: '费用项目',
    amountWan: '预算额(万元)',
    budgetBasis: '预算依据',
    optional: '选填',
    expenseTotalPrefix: '支出费用合计（万元，不含专项拨款）：',
    expenseTotalMiddle: '；对应主表预算总额',
    expenseTotalShort: '支出合计',
    yuan: '元',
    grantTotalPrefix: '专项拨款合计（万元）：',
    saveSuccess: '保存成功'
  },
  /** RPM · 成果登记 */
  rpmAchievement: {
    title: '成果登记',
    summaryTitle: '成果归集',
    totalCount: '合计',
    exportCollection: '导出归集',
    goCollection: '去成果归集',
    achvTitle: '成果名称',
    achvType: '类型',
    achvNo: '登记号/编号',
    achvNoShort: '登记号',
    publishDate: '发布日期',
    achvLevel: '级别',
    publishOrg: '发表/授予单位',
    authors: '作者',
    validationTypeRequired: '类型不能为空',
    validationTitleRequired: '名称不能为空',
    dialogAdd: '新增成果',
    dialogEdit: '修改成果'
  },
  /** RPM · 项目材料 */
  rpmProjectFile: {
    title: '项目材料',
    projectPlaceholder: '选择项目',
    portfolioOverviewHint:
      '未选项目时列表为跨项目汇总（权限内在研模块可读范围）；筛选项目后列表与上传默认归属该项目。可与「流程留痕」对照查阅变更与审批时间线。',
    goProjectManage: '去项目管理',
    goProcessTrace: '去流程留痕',
    uploadMaterial: '上传材料',
    emptySelectProject: '请先选择项目',
    docType: '材料类型',
    fileName: '文件名',
    file: '文件',
    downloadOpen: '下载/打开',
    uploadTime: '上传时间',
    fileNameDesc: '文件名说明',
    fileNameDescPh: '可选，默认可从上传文件带出',
    validationDocTypeRequired: '请选择材料类型',
    validationUploadRequired: '请上传文件',
    dialogAdd: '上传项目材料',
    dialogEdit: '修改项目材料',
    uploadSuccess: '上传成功',
    deleteConfirm: '是否确认删除该材料记录？',
    phase: {
      APPLY: '立项阶段',
      EXECUTE: '执行阶段',
      ACCEPTANCE: '验收与结题',
      COMMON: '通用',
      OTHER: '未分类'
    }
  },
  /** RPM · 月度/阶段填报 */
  rpmPeriodRecord: {
    title: '月度 / 阶段填报',
    alert: '项目下拉包含筹备、待审批、在研、暂停、待验收等未结题项目；已完结、结题或归档的项目不在此列表中。',
    portfolioOverviewHint:
      '未选项目时列表为跨项目汇总（权限内、与上方项目下拉一致的未结题项目范围）；筛选项目后列表聚焦于该项目填报记录。',
    goMilestone: '去项目进度与里程碑',
    goProjectManage: '去项目管理',
    addRecord: '新增填报',
    type: '类型',
    recordMode: '填报类型',
    bizYearMonth: '归属年月',
    bizYearMonthPlaceholder: '选择自然月',
    phaseName: '阶段名称',
    phaseNamePlaceholder: '如：中期检查、年度总结',
    reportDate: '填报日期',
    optional: '可选',
    progressSummary: '进展摘要',
    createTime: '填写时间',
    progressAndIssues: '进展与问题',
    progressPlaceholder: '阶段性成果、问题与下步计划',
    equipmentUsage: '设备使用情况',
    personnelNote: '人员投入说明',
    validationRecordModeRequired: '请选择填报类型',
    validationBizYearMonthRequired: '请选择归属年月',
    validationPhaseNameRequired: '请填写阶段名称',
    dialogAdd: '新增填报',
    dialogEdit: '修改填报',
    deleteConfirm: '是否确认删除该填报记录？',
    projectNotInScopeWarn: '该项目不在填报范围内（通常已结题或已归档），请从列表中选择在研项目'
  },
  /** RPM · 预算执行 */
  rpmBudgetExecution: {
    title: '预算执行',
    occurDate: '发生日期',
    amountYuan: '金额(元)',
    occurAmount: '发生金额',
    linkedBudget: '关联预算',
    linkedBudgetPlaceholder: '先选预算版本（可选）',
    budgetItem: '预算明细',
    budgetItemPlaceholder: '选在对应预算下的科目（可选）',
    voucherNo: '凭证号',
    summary: '摘要',
    detailFallback: '明细',
    validationAmountRequired: '金额不能为空',
    validationDateRequired: '日期不能为空',
    goBudgetItem: '去预算明细',
    dialogAdd: '新增预算执行',
    dialogEdit: '修改预算执行'
  },
  /** RPM · 项目字段变更申请 */
  rpmChangeRequest: {
    title: '项目字段变更申请',
    projectPlaceholder: '选择项目（含待审批；提交仍须满足在研等业务规则）',
    alert: '用于发起字段级变更申请（预算总额、负责人、承担部门、计划截止日期、任务安排）。审批通过后自动写入项目字段并留痕到变更履历。',
    portfolioOverviewHint:
      '未选项目时列表为跨项目字段变更申请汇总（权限内在研等范围内可读）；筛选项目后列表聚焦该项目的申请记录。可与「流程留痕」对照查看审批时间线。',
    goProjectManage: '去项目管理',
    goProcessTrace: '去流程留痕',
    submitApply: '提交申请',
    changeTitle: '标题',
    changedFields: '变更字段',
    applyReason: '申请说明',
    requestStatus: '申请状态',
    statusApproving: '待审批',
    statusApproved: '已通过',
    statusRejected: '已驳回',
    submitTime: '提交时间',
    submitDialogTitle: '提交字段变更申请',
    selectLeaderBtn: '跨部门选择负责人',
    recentDepts: '最近使用部门',
    targetLeaderUserId: '目标负责人',
    targetUndertakingDeptId: '目标承担部门',
    targetPlanEndDate: '目标计划截止日期',
    targetTotalBudgetAmount: '目标预算总额(元)',
    targetProgressPlan: '目标任务安排',
    approveDialogTitle: '字段变更审批',
    detailDialogTitle: '申请详情',
    beforeSnapshot: '变更前快照',
    afterSnapshot: '变更后快照',
    close: '关闭'
  },
  /** RPM · 项目流程与留痕 */
  rpmProcessTrace: {
    title: '项目流程与留痕',
    statusLog: '结构化履历',
    approvalTrace: '审批留痕',
    operator: '操作人：',
    emptyData: '暂无留痕数据',
    portfolioAlert: '未选项目时展示权限内各项目的流程与留痕（按时间混合排序，默认最多 300 条）。筛选项目后仅看该项目。',
    goProjectManage: '去项目管理',
    goProjectFile: '去项目材料',
    projectLabel: '所属项目'
  },
  /** RPM · 成果归集 */
  rpmAchievementCollection: {
    heroTitle: '成果归集 Achievement Collection',
    heroSubtitle: '项目成果按类型、时间与台账维度统一汇总',
    title: '成果归集',
    projectPlaceholder: '选择项目（正式申报通过：在研 / 完结 / 归档均可查看）',
    metricTotal: '成果总量',
    metricTotalDesc: '当前项目已登记成果总数',
    metricTypeCount: '成果类型数',
    metricTypeCountDesc: '已覆盖成果类别数量',
    metricLatestPublish: '最近发布日期',
    metricLatestPublishDesc: '最新成果发布时间',
    metricTotalDescPortfolio: '权限内在研模块可读范围内各项目成果总数',
    metricTypeCountDescPortfolio: '上述范围内已出现的成果类别数量',
    metricLatestPublishDescPortfolio: '全范围内最近一条带发布日期的成果时间',
    byTypeSummary: '按类型汇总',
    exportCollection: '导出归集表',
    goRegister: '去成果登记维护',
    goProjectManage: '去项目管理',
    portfolioOverviewHint: '未选项目时为跨项目总览；指标与列表均为权限内在研模块可读范围。筛选项目后查看单项目归集与导出。'
  },
  /** RPM · 经费管理总览 */
  rpmBudgetManage: {
    heroTitle: '经费管理 Budget Control',
    heroSubtitle: '预算版本、执行归集与经费留痕统一管理',
    title: '经费管理',
    projectPlaceholder: '选择项目（正式申报通过：在研 / 完结 / 归档均可查看）',
    recentMonths: '近{n}个月',
    metricBudgetVersions: '预算版本数',
    metricBudgetVersionsDesc: '近期开启与维护的预算版本',
    metricExecutionRecords: '执行记录条数',
    metricExecutionRecordsDesc: '已登记执行明细数量',
    metricCurrentItemRows: '当前版本明细行',
    metricCurrentItemRowsDesc: '当前预算版本可追踪明细数',
    overviewTitle: '经费总览（与预算总览口径一致）',
    goBudget: '维护预算版本',
    goBudgetItem: '维护预算明细',
    goBudgetExecution: '登记预算执行',
    goProjectManage: '去项目管理',
    exportBudgetCollection: '导出经费归集',
    exportMonthlyCollection: '导出按月归集',
    recentBudgetVersions: '近期预算版本（最多 10 条，倒序）',
    recentExecutionSummary: '近 {n} 个月预算执行汇总（按发生日期）',
    executedAmountYuan: '执行额(元)',
    cumulativeExecutedAmountYuan: '累计执行额(元)',
    yearCumulativeExecutedAmountYuan: '当年累计执行额(元)',
    portfolioOverviewHint: '未选项目时为跨项目经费总览（版本数、执行笔数、明细行数、按月汇总均为权限内聚合）。筛选项目后显示单项目总览并可导出该项目报表。'
  },
  /** 通用 · 用户选择弹窗 */
  userSelect: {
    dialogTitle: '用户选择',
    deptNamePh: '请输入部门名称',
    userName: '用户名称',
    userNamePh: '请输入用户名称',
    phonenumber: '手机号码',
    phonenumberPh: '请输入手机号码',
    userId: '用户编号',
    nickName: '用户昵称',
    dept: '部门',
    status: '状态',
    createTime: '创建时间'
  },
  /** 布局 · 组件尺寸 */
  sizeSelect: {
    large: '较大',
    default: '默认',
    small: '稍小'
  },
  /** 布局 · 右侧工具条 */
  rightToolbar: {
    hideSearch: '隐藏搜索',
    showSearch: '显示搜索',
    refresh: '刷新',
    columnToggle: '显示/隐藏列'
  },
  /** 布局 · 顶栏 */
  layout: {
    moreMenus: '更多菜单'
  },
  /** 布局 · 语言切换 */
  langSelect: {
    zh: '中文',
    en: 'English',
    switchOk: '切换语言成功！'
  },
  /** 通用 · 角色选择弹窗 */
  roleSelect: {
    dialogTitle: '角色选择',
    roleName: '角色名称',
    roleNamePh: '请输入角色名称',
    roleKey: '权限字符',
    roleKeyPh: '请输入权限字符',
    roleId: '角色编号',
    roleSort: '显示顺序',
    status: '状态',
    createTime: '创建时间'
  },
  /** 通用 · 文件/图片上传组件 */
  upload: {
    chooseFile: '选取文件',
    delete: '删除',
    tipStart: '请上传',
    tipSizeLead: '大小不超过',
    tipTypeLead: '格式为',
    tipEnd: '的文件',
    errTypeFile: '文件格式不正确, 请上传 {types} 格式文件!',
    errTypeImage: '文件格式不正确, 请上传 {types} 图片格式文件!',
    errCommaName: '文件名不正确，不能包含英文逗号!',
    errMaxSizeFile: '上传文件大小不能超过 {size} MB!',
    errMaxSizeImage: '上传头像图片大小不能超过 {size} MB!',
    errMaxCount: '上传文件数量不能超过 {limit} 个!',
    uploadingFile: '正在上传文件，请稍候...',
    uploadingImage: '正在上传图片，请稍候...',
    failFile: '上传文件失败',
    failImage: '上传图片失败',
    preview: '预览'
  },
  /** 通用 · 图标选择 */
  iconSelect: {
    pickPlaceholder: '点击选择图标',
    searchPlaceholder: '搜索图标'
  },
  /** 通用 · 富文本编辑器（Quill） */
  editor: {
    placeholder: '请输入内容',
    imageInsertFail: '图片插入失败',
    imageTypeInvalid: '图片格式错误!',
    errMaxSize: '上传文件大小不能超过 {size} MB!',
    uploading: '正在上传文件，请稍候...',
    uploadFail: '上传文件失败',
    tooltipLink: '请输入链接地址:',
    tooltipSave: '保存',
    tooltipVideo: '请输入视频地址:',
    headerNormal: '文本',
    headerH1: '标题1',
    headerH2: '标题2',
    headerH3: '标题3',
    headerH4: '标题4',
    headerH5: '标题5',
    headerH6: '标题6',
    fontSans: '标准字体',
    fontSerif: '衬线字体',
    fontMono: '等宽字体'
  }
};
