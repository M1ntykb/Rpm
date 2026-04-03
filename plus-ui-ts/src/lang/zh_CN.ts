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
      applyPlan: { title: '申报计划', desc: '发布、截止、停用计划' },
      applyRule: { title: '申报规则', desc: '维护分类差异化校验' },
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
  projectManage: {
    hero: {
      title: '项目组合管理 Project Portfolio',
      subtitle: '统一管理科研项目台账、进度与归档状态',
      refresh: '刷新数据'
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
      approvePassTime: {
        label: '通过时间',
        rangeSeparator: '至',
        startPlaceholder: '开始',
        endPlaceholder: '结束'
      }
    },
    actions: { search: '搜索', reset: '重置' },
    tabs: { inProgress: '在研项目（已通过申报）', archived: '结题归档项目' },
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
        exportDetail: '导出详情'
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
    tableColumns: {
      projectNo: '项目编号',
      projectName: '项目名称',
      category: '类别',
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
      reportingUnit: { label: '填报单位', placeholder: '如：技术创新中心（可与承担部门名称不同）' },
      applyFillDate: { label: '填报日期', placeholder: '申报表落款日期' },
      applicantName: { label: '申报人', placeholder: '默认当前登录用户，可修改' },
      applyAttachment: { label: '申报附件', help: '可上传佐证材料、补充说明等（与项目材料模块独立存储）' },
      plan: { label: '申报计划', placeholder: '请选择已发布的申报计划（提交预/正式申报前必选）' },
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
        gender: { male: '男', female: '女' }
      }
    },
    budget: {
      divider: '科研项目费用预算表',
      descriptionHtml:
        '按<strong>大类</strong>分区：开关可关闭整类（金额清零）；多选下拉勾选<strong>要填报的预算小项</strong>（含「其他」行），未选时展示该块全部行；「其他」行可修改费用项目名称。',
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
  }
};
