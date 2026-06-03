export default {
  // 路由国际化
  route: {
    dashboard: 'Dashboard',
    document: 'Document'
  },
  // 登录页面国际化
  login: {
    brandTitle: 'Research Project Management System',
    brandDesc: 'Data-driven governance for transparent and traceable research management.',
    brandEdition: 'Enterprise Edition',
    brandLine: 'Precise insight for high-quality research operations.',
    pageTitle: 'Sign In',
    pageDesc: 'Access the research project management workspace',
    tenant: 'Tenant',
    selectPlaceholder: 'Please select/enter a company name',
    username: 'Username',
    password: 'Password',
    newPassword: 'New Password',
    confirmPassword: 'Confirm Password',
    forgotPassword: 'Forgot Password?',
    resetPassword: 'Reset Password',
    resetPasswordSuccess: 'Password reset successful. Please sign in with your new password',
    cancel: 'Cancel',
    login: 'Login',
    logging: 'Logging...',
    code: 'Verification Code',
    rememberPassword: 'Remember me',
    switchRegisterPage: 'Sign up now',
    rule: {
      tenantId: {
        required: 'Please enter your tenant id'
      },
      username: {
        required: 'Please enter your account'
      },
      password: {
        required: 'Please enter your password'
      },
      newPassword: {
        required: 'Please enter your new password',
        length: 'New password length must be between {min} and {max}'
      },
      confirmPassword: {
        required: 'Please confirm your new password',
        equalToPassword: 'The two passwords do not match'
      },
      code: {
        required: 'Please enter a verification code'
      }
    },
    error: {
      captchaInvalid: 'Verification code is invalid or expired. Please try again',
      userNotExists: 'Account does not exist. Please check the username',
      userNotExistsForReset: 'Account not found. Unable to reset password',
      passwordNotMatch: 'The two passwords do not match',
      tenantInvalid: 'Current tenant is invalid (not found/disabled/expired). Please contact admin'
    },
    social: {
      wechat: 'Wechat Login',
      maxkey: 'MaxKey Login',
      topiam: 'TopIam Login',
      gitee: 'Gitee Login',
      github: 'Github Login'
    }
  },
  // 注册页面国际化
  register: {
    brandTitle: 'Research Project Management System',
    brandDesc: 'Unified access, standardized workflow, full traceability.',
    brandEdition: 'Enterprise Edition',
    brandLine: 'Create an account to collaborate on research project management.',
    pageTitle: 'Create Account',
    pageDesc: 'Sign up to access research project management features',
    registerDisabled: 'Registration is disabled for current tenant. Please contact your administrator.',
    systemPrompt: 'System Prompt',
    selectPlaceholder: 'Please select/enter a company name',
    username: 'Username',
    password: 'Password',
    confirmPassword: 'Confirm Password',
    register: 'Register',
    registering: 'Registering...',
    registerSuccess: 'Congratulations, your {username} account has been registered!',
    code: 'Verification Code',
    switchLoginPage: 'Log in with an existing account',
    rule: {
      tenantId: {
        required: 'Please enter your tenant id'
      },
      username: {
        required: 'Please enter your account',
        length: 'The length of the user account must be between {min} and {max}'
      },
      password: {
        required: 'Please enter your password',
        length: 'The user password must be between {min} and {max} in length',
        pattern: "Can't contain illegal characters: {strings}"
      },
      code: {
        required: 'Please enter a verification code'
      },
      confirmPassword: {
        required: 'Please enter your password again',
        equalToPassword: 'The password entered twice is inconsistent'
      }
    },
    error: {
      captchaInvalid: 'Verification code is invalid or expired. Please refresh and retry',
      userExists: 'This username already exists. Please use another one',
      tenantInvalid: 'Current tenant is invalid (not found/disabled/expired). Please contact admin'
    }
  },
  // 导航栏国际化
  navbar: {
    full: 'Full Screen',
    language: 'Language',
    dashboard: 'Dashboard',
    document: 'Document',
    message: 'Message',
    layoutSize: 'Layout Size',
    selectTenant: 'Select Tenant',
    layoutSetting: 'Layout Setting',
    personalCenter: 'Personal Center',
    logout: 'Logout'
  },
  // 首页国际化
  dashboard: {
    bannerTitle: 'Research Project Management System',
    bannerDesc:
      'Focus on project application, approval workflows, and in-progress management, offering a clear and lightweight operations workspace.',
    quickAccessHeader: 'Quick access',
    recentItemsHeader: 'Recent items',
    trendTitle: 'Trend (initiated projects / budget execution amount)',
    last6Months: 'Last 6 months',
    last12Months: 'Last 12 months',
    last24Months: 'Last 24 months',
    loading: 'Loading...',
    current: 'Current',
    recentLoadFailed: 'Failed to load recent items, please try again later.',
    quickEntries: {
      applyProject: { title: 'Project application', desc: 'Create and submit draft/formal applications' },
      projectPortfolio: { title: 'Project portfolio', desc: 'In-progress and archived overview, milestones, files' },
      applyBudget: { title: 'Application budget', desc: 'Same entry as project application; enter pre-approval budget in each project Edit dialog (Budget section)' },
      projectBudget: { title: 'Project budget', desc: 'After approval, maintain versioned budgets and lines; open Research Funding in the sidebar and filter by project' },
      budgetExecution: { title: 'Budget execution', desc: 'After approval, record execution entries aligned with budget line items' },
      budgetManage: { title: 'Budget dashboard', desc: 'Monthly rollups across projects, analytics, and exports (Funding Management / Budget Dashboard)' },
      applyPlan: { title: 'Application plans', desc: 'Publish, close, or disable plans; keep windows aligned with application rules (categories/stages)' },
      applyRule: { title: 'Application rules', desc: 'Maintain field checks for draft/formal submit; align with plan windows and categories' },
      orgUsers: { title: 'Organizations and users', desc: 'Maintain departments and leaders' }
    },
    stats: {
      totalProjects: { label: 'Total projects', tip: 'Includes drafts, applications, and in-progress' },
      pendingApproval: { label: 'Pending approvals', tip: 'Formal applications waiting for approval' },
      inProgress: { label: 'In-progress projects', tip: 'Enter execution after approval' },
      newThisMonth: { label: 'New this month', tip: 'Statistics scope can be extended by department' },
      budgetExecutionTotal: { label: 'Budget execution total', tip: 'Cumulative executed amount (yuan)' },
      achievementsTotal: { label: 'Total achievements', tip: 'Papers, patents, software copyrights, etc.' },
      milestonesTotal: { label: 'Milestone total', tip: 'Cumulative project milestone count' },
      overdueMilestones: { label: 'Overdue milestones', tip: 'Planned dates passed but not completed' }
    },
    chart: {
      legendInitiated: 'Initiated projects',
      legendBudgetExecution: 'Budget execution',
      axisInitiated: 'Initiated projects',
      axisBudgetExecution: 'Budget execution'
    }
  },
  /** Application plan admin page */
  rpmApplyPlan: {
    navHint: {
      title: 'How this page connects to the rest',
      body: 'Publishing or changing plans updates submission windows and selectable plans on Project Application. Keep plans aligned with Application Rules (category/stage checks) to reduce avoidable rejections.',
      linkProject: 'Go to project application',
      linkRule: 'Go to application rules',
      linkPortfolio: 'Go to project portfolio'
    },
    search: {
      planName: 'Plan name',
      planYear: 'Year',
      planStatus: 'Plan status',
      projectCategory: 'Project category',
      fuzzy: 'Keyword',
      all: 'All',
      search: 'Search',
      reset: 'Reset'
    },
    actions: { add: 'Add', edit: 'Edit', delete: 'Delete' },
    table: {
      planName: 'Plan name',
      planYear: 'Year',
      planCode: 'Code',
      category: 'Category',
      status: 'Status',
      applyWindow: 'Application window',
      canPreApply: 'Pre-apply',
      canFormalApply: 'Formal apply',
      actions: 'Actions',
      tipEdit: 'Edit',
      tipPublish: 'Publish',
      tipClose: 'Close',
      tipDisable: 'Disable',
      tipReopenDraft: 'Restore draft',
      tipDelete: 'Delete',
      btnPublish: 'Publish',
      btnClose: 'Close',
      btnDisable: 'Disable',
      btnReopenDraft: 'Restore draft'
    },
    form: {
      planName: 'Plan name',
      planYear: 'Plan year',
      planCode: 'Plan code',
      planCodePh: 'Unique per tenant; optional',
      projectCategory: 'Project category',
      undertakingDept: 'Dept scope',
      undertakingDeptPh: 'Empty = all tenants',
      selectPlaceholder: 'Select',
      planStatus: 'Plan status',
      canPreApply: 'Allow pre-application',
      canFormalApply: 'Allow formal application',
      yes: 'Yes',
      no: 'No',
      applyStart: 'Apply start',
      applyEnd: 'Apply end',
      applyStartPh: 'Start time',
      applyEndPh: 'End time',
      annualBudgetLimit: 'Annual budget cap',
      singleBudgetLimit: 'Per-project budget cap',
      guideContent: 'Application guide',
      attachmentOssIds: 'Plan attachments',
      attachmentOssIdsHelp: 'Upload guide documents and supporting files (stored in OSS automatically)',
      attachmentOssIdsPh: 'Comma-separated OSS IDs',
      remark: 'Remark'
    },
    dialog: { ok: 'OK', cancel: 'Cancel' },
    dialogTitle: { add: 'New application plan', edit: 'Edit application plan' },
    rules: {
      planName: 'Plan name is required',
      planYear: 'Plan year is required',
      projectCategory: 'Project category is required',
      applyStartTime: 'Apply start time is required',
      applyEndTime: 'Apply end time is required'
    },
    confirm: {
      delete: 'Delete the selected application plan(s)?',
      publish: 'Publish this plan? Projects may submit within the configured window.',
      close: 'Close this plan? Submissions will no longer be allowed.',
      disable: 'Disable this plan? Submissions will not be allowed.',
      reopenDraft: 'Restore this plan to draft status?'
    },
    msg: {
      addOk: 'Created successfully',
      updateOk: 'Updated successfully',
      deleteOk: 'Deleted successfully',
      published: 'Published',
      closed: 'Closed',
      disabled: 'Disabled',
      draftRestored: 'Restored to draft'
    }
  },
  /** Application rule admin page */
  rpmApplyRule: {
    navHint: {
      title: 'How this page connects to the rest',
      body: 'Rules run when users submit pre-formal and formal applications. Cross-check Application Plans (time windows and categories) to reduce front-line submission failures.',
      linkProject: 'Go to project application',
      linkPlan: 'Go to application plans',
      linkPortfolio: 'Go to project portfolio'
    },
    search: {
      ruleName: 'Rule name',
      ruleCode: 'Rule code',
      projectCategory: 'Project category',
      applyStage: 'Apply stage',
      status: 'Status',
      fuzzy: 'Keyword',
      all: 'All',
      search: 'Search',
      reset: 'Reset'
    },
    actions: { add: 'Add', edit: 'Edit', delete: 'Delete' },
    table: {
      ruleCode: 'Rule code',
      ruleName: 'Rule name',
      category: 'Category',
      stage: 'Stage',
      fieldCode: 'Field code',
      checkType: 'Check type',
      checkExpr: 'Expression',
      sortOrder: 'Sort',
      status: 'Status',
      actions: 'Actions',
      tipEdit: 'Edit',
      tipDelete: 'Delete',
      emptyCell: '—'
    },
    form: {
      ruleCode: 'Rule code',
      ruleName: 'Rule name',
      projectCategories: 'Project categories',
      applyStages: 'Apply stages',
      fieldCode: 'Field code',
      fieldCodePh: 'e.g. expected_target, total_budget_amount',
      checkType: 'Check type',
      checkExpr: 'Check expression',
      checkExprPh: 'e.g. 1~1000000, regex, enum values',
      errorMessage: 'Error message',
      sortOrder: 'Sort order',
      status: 'Status',
      remark: 'Remark',
      selectPlaceholder: 'Select'
    },
    dialog: { ok: 'OK', cancel: 'Cancel' },
    dialogTitle: { add: 'New application rule', edit: 'Edit application rule' },
    rules: {
      ruleCode: 'Rule code is required',
      ruleName: 'Rule name is required',
      projectCategories: 'Project category is required',
      applyStages: 'Apply stage is required',
      fieldCode: 'Field code is required',
      checkType: 'Check type is required',
      errorMessage: 'Error message is required'
    },
    confirm: { delete: 'Delete the selected application rule(s)?' },
    msg: { addOk: 'Created successfully', updateOk: 'Updated successfully', deleteOk: 'Deleted successfully' }
  },
  projectManage: {
    hero: {
      title: 'Project Portfolio',
      subtitle: 'Unified management of research project ledgers, progress, and archived status',
      refresh: 'Refresh data'
    },
    fundingGuide: {
      title: 'Where to maintain in-project funding?',
      body: 'This page is for portfolio overview and archive-style navigation (milestones, traces, materials). To edit budget versions/lines or register budget execution entries, open Research Funding in the sidebar and filter by project. For cross-project monthly rollups and exports, use Funding Management / Budget Dashboard.',
      linkBudget: 'Project budget',
      linkBudgetExecution: 'Budget execution',
      linkDashboard: 'Budget dashboard'
    },
    metrics: {
      inProgress: { title: 'In-Progress Projects', desc: 'Approved for application and currently in execution' },
      archived: { title: 'Closed & Archived', desc: 'Historical project records with traceability' },
      total: { title: 'Total Projects', desc: 'Statistics under current filter conditions' }
    },
    tableHeader: 'Project List',
    filters: {
      projectNo: { label: 'Project No.', placeholder: 'Keyword search' },
      projectName: { label: 'Project Name', placeholder: 'Keyword search' },
      projectCategory: { label: 'Category', placeholder: 'All' },
      subjectAttribute: { label: 'Subject Attribute', placeholder: 'All attributes' },
      undertakingDept: { label: 'Department', placeholder: 'Select department' },
      leader: { label: 'Leader', placeholder: 'All leaders' },
      projectStatus: { label: 'Progress Status', placeholder: 'All statuses' },
      approvePassTime: { label: 'Approval Date', rangeSeparator: 'to', startPlaceholder: 'Start', endPlaceholder: 'End' }
    },
    actions: { search: 'Search', reset: 'Reset' },
    viewMode: { table: 'Table View', card: 'Project Cards' },
    tabs: { inProgress: 'In-Progress Projects (Approved)', archived: 'Closed & Archived Projects' },
    card: {
      empty: 'No project data',
      category: 'Category',
      subjectAttribute: 'Subject Attribute',
      leader: 'Leader',
      dept: 'Department',
      approvePassTime: 'Approval Date',
      metrics: {
        milestone: 'Milestones',
        budgetExecution: 'Budget Exec',
        achievement: 'Achievements'
      }
    },
    tableColumns: {
      projectNo: 'Project No.',
      projectName: 'Project Name',
      category: 'Category',
      leader: 'Leader',
      undertakingDept: 'Undertaking Dept',
      projectStatus: 'Project Status',
      approvePassTime: 'Approval Date',
      entrySource: 'Entry Source',
      actions: 'Actions'
    },
    tableActions: {
      detail: 'Details',
      milestoneDetail: 'Milestone Progress',
      processTrace: 'Process Trace',
      projectFile: 'Project Materials',
      supplementArchive: 'Supplement Archive'
    },
    drawer: {
      title: 'Project Details',
      actions: {
        milestoneDetail: 'Milestone Progress',
        processTrace: 'Process Trace',
        statusLog: 'Status Change Log',
        exportDetail: 'Export Details',
        budgetManage: 'Budget dashboard',
        achievementCollection: 'Achievement collection',
        changeRequest: 'Field change',
        statusRequest: 'Status change request',
        budget: 'Project budget',
        budgetItem: 'Budget items',
        budgetExecution: 'Budget execution',
        projectMaterial: 'Project materials'
      },
      metrics: {
        milestones: { title: 'Milestones (Completed / Total)' },
        budgetExecution: { title: 'Budget Execution (Count / Amount)' },
        achievements: { title: 'Achievements' }
      },
      sections: {
        baseInfo: 'Basic Info',
        closureInfo: 'Closure Info',
        members: 'Main Project Members',
        latestMilestones: 'Latest Milestones (5)',
        latestBudgetExecutions: 'Latest Budget Executions (5)',
        latestAchievements: 'Latest Achievements (5)'
      },
      labels: {
        projectNo: 'Project No.',
        projectName: 'Project Name',
        projectCategory: 'Category',
        projectStatus: 'Project Status',
        leader: 'Leader',
        undertakingDept: 'Undertaking Department',
        planStartDate: 'Planned Start Date',
        planEndDate: 'Planned End Date',
        totalBudgetAmount: 'Total Budget (yuan)',
        approvePassTime: 'Approval Date',
        researchSummary: 'Research Summary',
        backgroundNecessity: 'Background & Necessity',
        researchFoundation: 'Research Foundation & Conditions',
        progressPlan: 'Progress Plan',
        expectedTarget: 'Expected Goals',
        technicalRoute: 'Technical Route',
        innovationPoints: 'Innovation Points',
        expectedBenefits: 'Expected Benefits & Applications',
        keywords: 'Keywords',
        remark: 'Remarks',
        closureSummary: 'Closure Notes',
        acceptanceResult: 'Acceptance Conclusion',
        acceptanceDate: 'Acceptance Date',
        archiveTime: 'Archive Time',
        archiveUserName: 'Archived By'
      },
      memberColumns: {
        name: 'Name',
        gender: 'Gender',
        age: 'Age',
        education: 'Education',
        major: 'Major',
        title: 'Title',
        position: 'Position',
        projectRole: 'Role in Project'
      },
      latestMilestones: {
        columns: { name: 'Name', status: 'Status', planDate: 'Planned Date', actualDate: 'Actual Date' }
      },
      latestBudgetExecutions: {
        columns: { occurDate: 'Occurrence Date', amount: 'Amount', voucherNo: 'Voucher No.', summary: 'Summary' }
      },
      latestAchievements: {
        columns: { title: 'Achievement Name', type: 'Type', publishDate: 'Publish Date', publishOrg: 'Publishing Organization' }
      }
    },
    statusLogDialog: {
      title: 'Project Status Change Log (Structured Trace)',
      actions: { exportExcel: 'Export Excel' },
      tableColumns: {
        operateTime: 'Operation Time',
        changeType: 'Change Type',
        fieldCode: 'Field',
        beforeValue: 'Before',
        afterValue: 'After',
        changeReason: 'Reason',
        operatorNickName: 'Operator'
      }
    }
  },
  historicalArchive: {
    guide: {
      title: 'Historical Project Archive',
      body: 'Backfill pre-system completed projects or supplement closed/archived projects with application form, budget, and closure data. Flow: draft → parse/edit → confirm archive.'
    },
    tabs: { draft: 'Draft Records', archived: 'Archived Historical' },
    columns: { entrySource: 'Entry Source' },
    actions: {
      createDraft: 'New Draft',
      deleteDraft: 'Delete Draft',
      edit: 'Edit',
      confirm: 'Confirm Archive',
      saveDraft: 'Save Draft',
      saveAndConfirm: 'Save & Confirm',
      saveSupplement: 'Save Supplement',
      confirmSupplement: 'Confirm Supplement'
    },
    editor: {
      titleNew: 'New Historical Record',
      titleDraft: 'Edit: {name}',
      titleSupplement: 'Supplement: {name}',
      titleReadonly: 'View: {name}',
      tabs: {
        basic: 'Basic Info',
        members: 'Members',
        body: 'Application Body',
        budget: 'Apply Budget',
        closure: 'Closure',
        attachment: 'Attachments & Parse'
      }
    },
    form: {
      projectNoHint: 'Optional; auto-generated on confirm if empty',
      closureSummary: 'Closure Summary',
      acceptanceResult: 'Acceptance Result',
      acceptanceDate: 'Acceptance Date',
      archiveBoxNo: 'Archive Box No.',
      archiveLocation: 'Archive Location'
    },
    parse: { selectAttachment: 'Select attachment', success: 'Parse result merged into form' },
    confirmArchive: 'Project will be set to ARCHIVED and key fields locked. Continue?',
    confirmDelete: 'Delete selected historical drafts?',
    msg: {
      saveOk: 'Saved',
      confirmOk: 'Archive confirmed',
      supplementConfirmOk: 'Supplement confirmed',
      deleteOk: 'Deleted'
    }
  },
  projectApply: {
    labels: {
      projectName: 'Project Name',
      projectNo: 'Project No.',
      projectCategory: 'Project Category',
      subjectAttribute: 'Subject Attribute',
      applyStatus: 'Application Stage',
      projectStatus: 'Project Status',
      undertakingDept: 'Undertaking Department'
    },
    placeholders: {
      fuzzyQuery: 'Keyword search',
      projectNoFuzzy: 'Keyword search (generated after approval)',
      all: 'All',
      selectDept: 'Select Department'
    },
    actions: {
      search: 'Search',
      reset: 'Reset',
      export: 'Export',
      addDraft: 'Add Draft',
      edit: 'Edit',
      delete: 'Delete',
      submitPre: 'Pre-Submission',
      submitFormal: 'Formal Submission'
    },
    fundingGuide: {
      title: 'Funding entry points',
      body: 'This page is for application workflow and stage tracking. Fill application budget inside the Edit dialog (Budget section). After approval, maintain versioned budgets and execution lines from Research Funding in the sidebar, or use the shortcuts below. For cross-project monthly rollups and exports, open Budget Dashboard. With menu permissions, use Application Plans/Rules below to tune windows and validation.',
      linkPortfolio: 'Project portfolio',
      linkBudget: 'Project budget',
      linkBudgetExecution: 'Budget execution',
      linkDashboard: 'Budget dashboard',
      linkApplyPlan: 'Application plans',
      linkApplyRule: 'Application rules'
    },
    tableColumns: {
      projectNo: 'Project No.',
      projectName: 'Project Name',
      category: 'Category',
      subjectAttribute: 'Subject Attribute',
      applyStatus: 'Application Stage',
      projectStatus: 'Project Status',
      leader: 'Leader',
      applicantName: 'Applicant',
      undertakingDept: 'Undertaking Dept',
      totalBudget: 'Budget (yuan)',
      createTime: 'Created At',
      actions: 'Actions'
    },
    form: {
      projectName: { label: 'Project Name', placeholder: 'Project Name' },
      projectCategory: {
        label: 'Project Category',
        placeholder: 'Please select',
        otherOption: 'Other',
        otherHelp: 'When "Other" is selected, all published application plans are listed'
      },
      subjectAttribute: { label: 'Subject Attribute', placeholder: 'Please select subject attribute' },
      reportingUnit: { label: 'Reporting Unit', placeholder: 'e.g., Technology Innovation Center (may differ from Undertaking Dept.)' },
      applyFillDate: { label: 'Reporting Date', placeholder: 'Application form closing date' },
      applicantName: { label: 'Applicant', placeholder: 'Default current login user, can be edited' },
      applyAttachment: {
        label: 'Application Attachments',
        help: 'Supports .doc / .docx / .pdf application forms and supporting materials (stored independently from the project materials module)'
      },
      parseFromAttachment: 'Parse from attachment',
      plan: {
        label: 'Application Plan',
        placeholder: 'Please select a published application plan (required before submitting pre/formal applications)',
        optionLabel: '{planName} ({planYear} · {projectCategory})'
      },
      undertakingDept: { label: 'Undertaking Department', placeholder: 'Select Undertaking Department' },
      leaderUserId: { label: 'Project Leader', placeholder: 'Select department first, then select leader' },
      planStartDate: { label: 'Planned Start Date', placeholder: 'Planned Start' },
      planEndDate: { label: 'Planned End Date', placeholder: 'Planned End' },
      totalBudgetAmount: {
        label: 'Total Project Funding (10k yuan)',
        help: 'Aggregated expenditure categories from the budget table below (excluding special grants)'
      },
      appliedBudgetAmount: {
        label: 'Requested Funding (10k yuan)',
        help: '= Total project funding (10k yuan) + total special grants (10k yuan), consistent with the cover "Requested Funding"'
      },
      keywords: { label: 'Keywords', placeholder: 'Technical keywords, business modules, etc. (comma-separated, optional)' },
      backgroundNecessity: {
        label: 'Main Purpose, Significance, and Necessity',
        placeholder: 'Project background & necessity, market demand, conversion prospects, and industrial impact, etc.'
      },
      researchFoundation: {
        label: 'Research Work Foundation and Conditions',
        placeholder: 'Existing technology and work foundation, available conditions, existing achievements, whether there is a carrier, etc.'
      },
      progressPlan: {
        label: 'Project Progress Plan',
        placeholder: 'Describe time nodes and main tasks by stage (can align with planned start/end dates)'
      },
      expectedTarget: { label: 'Research Objectives', placeholder: 'Overall goals, specific achievement forms, intellectual property, etc.' },
      researchSummary: {
        label: 'Main Research & Development Contents',
        placeholder: 'Specific R&D contents and key points; can be described in bullet points'
      },
      innovationPoints: {
        label: 'Innovation Points and Key Technical Problems to Solve',
        placeholder: 'Main technical characteristics, innovation points, key technical problems to solve'
      },
      technicalRoute: { label: 'Methods & Technical Route', placeholder: 'Research methods, process technical route, implementation plan, etc.' },
      expectedBenefits: {
        label: 'Expected Benefits & Applications',
        placeholder: 'Economic and social benefit analysis and achievement applications, industrialization alignment'
      },
      remark: { label: 'Other Notes', placeholder: 'Optional' },
      members: {
        divider: 'Main Project Members (typically <=5 people; hard projects 5~10 people)',
        addButton: 'Add Member',
        columns: {
          name: 'Name',
          gender: 'Gender',
          age: 'Age',
          education: 'Education',
          major: 'Major',
          title: 'Title',
          position: 'Position',
          projectRole: 'Role in Project',
          actions: 'Actions'
        },
        placeholders: {
          name: 'Name',
          gender: 'Gender',
          education: 'Undergrad/Master/PhD',
          major: 'Major',
          title: 'Title',
          position: 'Position',
          projectRole: 'e.g., Project Chief / Comprehensive Research'
        },
        gender: { male: 'Male', female: 'Female' },
        educationOptions: {
          highSchool: 'High school',
          vocational: 'Vocational secondary',
          associate: 'Associate',
          bachelor: 'Bachelor',
          master: 'Master',
          doctor: 'Doctor',
          other: 'Other'
        }
      }
    },
    budget: {
      divider: 'Budget Table for Research Projects',
      descriptionHtml:
        'Partition by major categories: switches can disable entire category (amounts cleared); use multi-select to choose which budget lines to fill (including “Other” lines); leave empty to show all lines in the block. “Other” lines allow editing the expense item name.',
      exportButton: 'Export Budget Table (Excel)',
      switch: { activeText: 'Fill In This Category', inactiveText: 'Do Not Fill' },
      childSelect: { placeholder: 'Multi-select budget lines (empty = show all in this block)' },
      tableColumns: {
        index: 'No.',
        subject: 'Expense Item',
        amountWan: 'Amount (10k yuan)',
        remark: 'Budget Basis'
      },
      placeholders: { optional: 'Optional' },
      summary: {
        expenseTotalPrefix: 'Expense Total (10k yuan, excluding special grants): ',
        correspondsTo: '; corresponds to ',
        yuanSuffix: ' yuan',
        specialGrantTotalPrefix: 'Special Grant Total (10k yuan): ',
        appliedBudgetTotalPrefix: 'Requested Funding Total (10k yuan): '
      }
    },
    dialog: {
      confirm: 'Confirm',
      cancel: 'Cancel',
      titleDraft: 'Technology Research Project Application (Draft)',
      titleFormal: 'Technology Research Project Application'
    },
    parse: {
      previewTitle: 'Parsed application form',
      template: 'Template',
      file: 'Source file',
      overwrite: 'Overwrite existing form values',
      apply: 'Apply to form',
      attachmentSelectPh: 'Select attachment to parse',
      attachmentHint: 'Supports .doc / .docx / .pdf; pick the source below (docx preferred, then doc)',
      noAttachment: 'Please upload a .doc, .docx or .pdf application form first',
      saveFirst: 'Save the draft first (project ID required)',
      parsing: 'Parsing application form…',
      success: 'Parsed content applied; please review and save',
      empty: 'No fillable fields recognized; ensure the attachment is a standard doc/docx/pdf form',
      notes: 'Parse notes',
      selectAll: 'Select all',
      selectNone: 'Clear',
      pdfRecommended: 'PDF recommended',
      groupSelectAll: 'Select group',
      memberPreview: 'Member preview',
      bodyPreview: 'Body preview',
      bodyPreviewSection: 'Section',
      bodyPreviewLength: 'Chars',
      bodyPreviewSnippet: 'Snippet',
      charCountSuffix: ' chars',
      memberCountSuffix: '',
      groups: {
        cover: 'Cover',
        body: 'Body',
        members: 'Members',
        budget: 'Expense budget table'
      },
      fields: {
        leaderName: 'Project leader (name)',
        memberList: 'Core project members',
        budgetLines: 'Expense budget lines (detail)'
      }
    },
    validation: {
      budgetTotalRequired: 'Budget total is required',
      budgetTotalPositive: 'Budget total must be greater than 0',
      planEndAfterStart: 'The plan end date cannot be earlier than the plan start date',
      projectNameRequired: 'Project name cannot be empty',
      projectCategoryRequired: 'Project category cannot be empty',
      subjectAttributeRequired: 'Subject attribute cannot be empty',
      reportingUnitRequired: 'Please enter the approval unit / reporting unit',
      undertakingDeptRequired: 'Undertaking department cannot be empty',
      leaderRequired: 'Responsible person cannot be empty',
      planStartDateRequired: 'Plan start date cannot be empty',
      planEndDateRequired: 'Plan end date cannot be empty',
      backgroundNecessityRequired: 'Please enter the main purpose, significance, and necessity',
      researchFoundationRequired: 'Please enter the research work foundation and conditions',
      progressPlanRequired: 'Please enter the project progress plan',
      expectedTargetRequired: 'Please enter the research objectives',
      researchSummaryRequired: 'Please enter the main research & development contents',
      innovationPointsRequired: 'Please enter the innovation points and key technical problems to solve',
      technicalRouteRequired: 'Please enter the research methods and technical route',
      expectedBenefitsRequired: 'Please enter the expected benefits and applications'
    },
    modal: {
      exportBudgetWarning: 'Please save the project before exporting the budget table',
      success: {
        modify: 'Update successful',
        add: 'Add successful',
        delete: 'Delete successful',
        submitPre: 'Pre-submission submitted successfully',
        submitFormal: 'Formal submission submitted successfully'
      },
      confirm: {
        deleteSelected: 'Are you sure you want to delete the selected projects?',
        submitPre: 'Confirm to submit "{projectName}" from draft to pre-submission?',
        submitFormal: 'Confirm to submit "{projectName}" for formal submission? After submission, it will enter the project approval phase.'
      }
    }
  },
  /** Workflow unified RPM task page */
  rpmWorkflowHandle: {
    titles: {
      projectApproval: 'Project approval · summary',
      statusRequest: 'Project status change request',
      projectChange: 'Project change request',
      generic: 'Research workflow task'
    },
    labels: {
      flowCode: 'Flow code',
      businessId: 'Business ID',
      statusFrom: 'Status (from)',
      statusTo: 'Status (to)',
      applyReason: 'Reason',
      changeTitle: 'Change title',
      changeContent: 'Change description',
      projectNo: 'Project No.',
      projectName: 'Project name',
      applyStatus: 'Application stage',
      lifecycle: 'Lifecycle',
      leader: 'Leader',
      undertakingDept: 'Undertaking department',
      totalBudgetYuan: 'Total budget (yuan)',
      appliedBudgetYuan: 'Requested funding (yuan)',
      diffField: 'Changed field',
      diffBefore: 'Before',
      diffAfter: 'After'
    },
    sections: {
      projectExtra: 'Additional project context',
      projectExtraCollapse: 'Expand to view summary / necessity / objectives (for approvers)',
      statusAttachments: 'Status change attachments',
      changeSnapshots: 'Change snapshots (JSON formatted when possible)',
      changeDiffTitle: 'Snapshot diff (changed fields only)',
      snapshotBefore: 'Before snapshot',
      snapshotAfter: 'After snapshot'
    },
    formLabels: {
      researchSummary: 'R&D contents summary',
      backgroundNecessity: 'Background & necessity',
      expectedTarget: 'Expected objectives'
    },
    diffFields: {
      leaderUserId: 'Leader',
      undertakingDeptId: 'Undertaking department',
      planEndDate: 'Planned end date',
      totalBudgetAmount: 'Total budget amount',
      progressPlan: 'Progress plan'
    },
    taskBanner: {
      flowFallback: 'Workflow',
      nodeFallback: 'Current node',
      titlePrefix: 'Title: ',
      codePrefix: 'Code: '
    },
    errors: {
      missingBusinessId: 'Missing business id in URL',
      cannotResolveFlow: 'Cannot resolve flow code (open from todo or ensure flowCode in URL)',
      statusRequestNoProject: 'Status request is missing projectId',
      changeNoProject: 'Change request is missing projectId',
      unsupportedFlow: 'Unsupported flow type: {code}. Please configure a dedicated form path in the process designer.',
      loadFailed: 'Failed to load business data',
      missingTaskId: 'Missing taskId; cannot open approval dialog'
    },
    empty: '—'
  },
  /** Project approval management */
  rpmApproval: {
    pageGuide: {
      title: 'Formal application handling paths',
      line1:
        'When the handling channel is Workflow center (to-do): use My Tasks → My To-Do with flowCode=rpm_project_approval; Approve on this page is usually not the primary path.',
      line2:
        'When the channel is Approval page: rpm_admin may approve here first; once workflows are healthy you can still switch to the to-do path.',
      linkTodo: 'Open formal approval to-do list'
    },
    alerts: {
      gotoTodo:
        'This project has a formal approval workflow. Please handle it under My Tasks → My To-Do. Super admins may still use Approve on this page as a fallback.',
      adminFallback: 'A process instance is linked. Prefer handling it in the workflow center; this account may use this page for fallback approval.',
      manualFormalNoFlow:
        'No formal approval workflow instance is linked (process not published, start failed, or degraded). rpm_admin may approve formal application on this page; once workflows are healthy, use the to-do path instead.'
    },
    drawer: { detailTitle: 'Approval detail', historyTitle: 'Approval history' },
    table: {
      projectNo: 'Project No.',
      projectName: 'Project Name',
      applyStatus: 'Application stage',
      approveStatus: 'Approval status',
      flowStarted: 'Formal workflow',
      flowStartedYes: 'Started',
      flowNotStarted: 'Not started',
      leader: 'Leader',
      undertakingDept: 'Undertaking dept',
      submitTime: 'Submitted at',
      approvalTime: 'Approved at',
      actions: 'Actions',
      detail: 'Detail',
      history: 'History',
      approve: 'Approve',
      gotoTodo: 'Go to To-do',
      historyTime: 'Time',
      historyStage: 'Stage',
      historyResult: 'Result',
      historyOperator: 'Operator',
      historyOpinion: 'Opinion',
      approvalChannel: 'Handling channel',
      workflowLinked: 'Instance linked'
    },
    search: {
      projectName: 'Project name',
      fuzzy: 'Keyword',
      applyStatus: 'Application stage',
      approveStatus: 'Approval status',
      all: 'All',
      search: 'Search',
      reset: 'Reset'
    },
    detail: {
      projectNo: 'Project No.',
      projectName: 'Project Name',
      applyStatus: 'Application stage',
      projectStatus: 'Project status',
      approveStatus: 'Approval status',
      flowInstanceId: 'Process instance ID',
      formalFlowCode: 'Formal approval flow code',
      formalApprovalChannel: 'Handling channel (server)',
      formalWorkflowLinked: 'Workflow instance linked',
      leader: 'Leader',
      undertakingDept: 'Undertaking dept',
      opinion: 'Overall opinion',
      unitOpinion: 'Reporting unit opinion',
      committeeOpinion: 'S&T innovation committee (expert) opinion',
      committeeDirectorOpinion: 'Committee director opinion',
      remark: 'Remark'
    },
    form: {
      approveResult: 'Decision',
      pass: 'Approve',
      reject: 'Reject',
      unitOpinion: 'Reporting unit opinion',
      committeeOpinion: 'S&T innovation committee (expert) opinion',
      committeeDirectorOpinion: 'Committee director opinion',
      generalRemark: 'General remark',
      confirm: 'OK',
      cancel: 'Cancel'
    },
    formalFlowCodeValue: 'rpm_project_approval',
    channel: {
      flowCenter: 'Workflow center (to-do)',
      approvalPage: 'Approval page',
      na: 'N/A'
    },
    formalLinked: { yes: 'Yes', no: 'No' },
    dialog: { approveTitle: 'Approval', approveTitleWithProject: 'Approval - {name}' },
    approveStatus: { pending: 'Pending', approved: 'Approved', rejected: 'Rejected' },
    stage: { preApply: 'Pre-application', formalApply: 'Formal application' },
    result: { pass: 'Approved', reject: 'Rejected', pending: 'Pending' },
    validation: { approveResultRequired: 'Please select a decision' },
    msg: { submitSuccess: 'Submitted successfully' },
    dash: '-'
  },
  /** Workflow · My to-do */
  workflowTaskWait: {
    selectApplicant: 'Select applicant',
    rpmApprovalFlowHint:
      'You are viewing formal approval to-dos (flowCode=rpm_project_approval). If no task appears, return to Approval Management to verify channel and process publish status.',
    goApprovalManage: 'Go to Approval Management',
    scopeHintMineOnly:
      'This account can view only personal to-dos. To inspect all tasks, request the workflow:task:monitor permission from an administrator.',
    scopeHintWithMonitor: 'This account has monitor permission and can switch between Mine only / All tasks for approval triage.',
    taskName: 'Task name',
    taskNamePh: 'Task name',
    flowName: 'Process name',
    flowNamePh: 'Process name',
    flowCode: 'Process code',
    flowCodePh: 'Process code',
    scopeLabel: 'Task scope',
    scopeMine: 'Mine only',
    scopeAll: 'All tasks',
    search: 'Search',
    reset: 'Reset',
    index: 'No.',
    businessCode: 'Business code',
    businessTitle: 'Business title',
    categoryName: 'Category',
    applicant: 'Applicant',
    assignee: 'Assignee',
    assigneeNone: 'None',
    flowStatus: 'Status',
    createTime: 'Created at',
    actions: 'Actions',
    handle: 'Open',
    version: 'Version',
    flowTaskStatus: 'Task status',
    view: 'View',
    modifyAssignee: 'Change assignee',
    urge: 'Urge',
    tabWaiting: 'To-do',
    tabFinished: 'Done',
    processMeddle: 'Intervene',
    formPathMissing:
      'This task has no formPath configured. Ask an administrator to maintain it in process definition, or use an rpm_* flow code to route to the unified RPM handler page.',
    confirmSubmit: 'Submit this change?',
    operationSuccess: 'Succeeded',
    selectUserRequired: 'Please select a user'
  },
  /** Workflow · My initiated */
  workflowMyDocument: {
    categoryFilterPh: 'Filter category',
    instanceState: 'State',
    active: 'Active',
    suspended: 'Suspended',
    flowStatus: 'Process status',
    startTime: 'Started at',
    edit: 'Edit',
    delete: 'Delete',
    revoke: 'Revoke',
    confirmDelete: 'Delete this instance?',
    deleteSuccess: 'Deleted',
    confirmRevoke: 'Revoke this application?',
    revokeSuccess: 'Revoked',
    revokeMessage: 'Applicant revoked the process.'
  },
  /** Workflow · Process instances (monitor) */
  workflowProcessInstance: {
    tabRunning: 'Running',
    tabFinished: 'Finished',
    endTime: 'Ended at',
    invalidate: 'Invalidate',
    invalidateReasonPh: 'Reason for invalidation',
    popoverCancel: 'Cancel',
    popoverConfirm: 'OK',
    variables: 'Variables',
    dialogVariablesTitle: 'Process variables',
    varFlowNamePrefix: 'Process definition:',
    variableKey: 'Variable key',
    variableKeyPh: 'Variable key',
    variableValue: 'Value',
    variableValuePh: 'Variable value',
    validationKeyRequired: 'Key is required',
    validationValueRequired: 'Value is required',
    dialogProcessDefinition: 'Process definition',
    identifierKey: 'Definition key',
    deployTime: 'Deployed at',
    confirmInvalidate: 'Invalidate this instance?'
  },
  /** Workflow · Process definition */
  workflowProcessDefinition: {
    add: 'Add',
    edit: 'Edit',
    delete: 'Delete',
    deployFile: 'Deploy JSON',
    export: 'Export',
    tabPublished: 'Published',
    tabUnpublished: 'Draft',
    activityStatus: 'Active state',
    publishStatus: 'Publish state',
    tagUnpublished: 'Draft',
    tagPublished: 'Published',
    tagInvalid: 'Invalid',
    deleteFlow: 'Delete',
    copyFlow: 'Copy',
    designFlow: 'Design',
    viewFlow: 'View',
    publishFlow: 'Publish',
    deployCategoryLabel: 'Target category:',
    uploadClickJson: 'Click or drop a JSON workflow file',
    uploadJsonOnly: 'JSON only',
    uploadPsNote: 'Use exports from this project’s model manager when deploying.',
    formCategory: 'Category',
    formFlowCode: 'Process code',
    formFlowCodePh: 'Process code',
    formFlowName: 'Process name',
    formFlowNamePh: 'Process name',
    designerMode: 'Designer mode',
    designerClassic: 'Classic',
    designerMimic: 'DingTalk-like',
    processConfig: 'Options',
    autoPassNext: 'Auto-approve when the next assignee is the current handler',
    dynamicForm: 'Dynamic form',
    yes: 'Yes',
    no: 'No',
    formPath: 'Form path',
    formPathPh: 'Form path',
    dialogCancel: 'Cancel',
    dialogSave: 'Save',
    dialogDeployTitle: 'Deploy workflow file',
    dialogAddTitle: 'New definition',
    dialogEditTitle: 'Edit definition',
    validationCategory: 'Category is required',
    validationFlowName: 'Name is required',
    validationFormCustom: 'Select dynamic form option',
    validationModelValue: 'Designer mode is required',
    validationFlowCode: 'Code is required',
    deleteConfirm: 'Delete definitions with code(s) 【{codes}】?',
    publishConfirm: 'Publish 【{code}】 version 【{version}】? Existing published version will become invalid.',
    suspendConfirm: 'Suspend 【{name}】? No tasks under this process may proceed.',
    activateConfirm: 'Activate 【{name}】? Tasks under this process may proceed.',
    errRootCategory: 'Cannot use the root node as category.',
    errSelectCategory: 'Select a category on the left first.',
    deploySuccess: 'Deployed',
    publishSuccess: 'Published',
    hint: 'Notice',
    copyConfirm: 'Copy definition 【{code}】 version 【{version}】?',
    msgBoxConfirm: 'OK',
    msgBoxCancel: 'Cancel'
  },
  /** Workflow · Process category */
  workflowCategory: {
    categoryName: 'Category name',
    categoryNamePh: 'Category name',
    expandCollapse: 'Expand / collapse',
    displayOrder: 'Order',
    createTime: 'Created at',
    parentCategory: 'Parent category',
    parentCategoryPh: 'Select parent',
    sort: 'Sort',
    tooltipEdit: 'Edit',
    tooltipAdd: 'Add child',
    tooltipDelete: 'Delete',
    dialogAdd: 'Add category',
    dialogEdit: 'Edit category',
    validationCategoryId: 'Category ID is required',
    validationParent: 'Select a parent category',
    validationName: 'Name is required',
    deleteConfirm: 'Delete category "{name}"?'
  },
  /** Workflow · SpEL */
  workflowSpel: {
    componentName: 'Bean name',
    componentNamePh: 'Spring bean name',
    methodName: 'Method',
    methodNamePh: 'Method name',
    methodNameCol: 'Method',
    paramNames: 'Parameters',
    spelExpr: 'SpEL',
    remark: 'Remark',
    remarkPh: 'Remark',
    tipComponentBean: 'Spring bean name, e.g. spelRuleComponent',
    tipMethodName: 'Method on the bean, e.g. selectDeptLeaderById',
    tipMethodParams: 'Comma-separated args, e.g. deptId; single-arg shortcut supports one parameter only',
    methodParams: 'Arguments',
    methodParamsPh: 'Method arguments',
    previewExample: 'e.g. #{@bean.method(#arg)} or ${arg}',
    fillComponentMethod: 'Enter bean name and method',
    statusNormal: 'Enabled',
    statusDisabled: 'Disabled',
    dialogAdd: 'Add SpEL definition',
    dialogEdit: 'Edit SpEL definition',
    validationStatus: 'Status is required',
    deleteConfirm: 'Delete SpEL definition id "{id}"?'
  },
  /** Workflow · Leave demo */
  workflowLeave: {
    leaveDays: 'Days',
    leaveDaysPh: 'Days',
    rangeTo: 'to',
    export: 'Export',
    leaveType: 'Leave type',
    startTime: 'Start',
    endTime: 'End',
    leaveReason: 'Reason',
    typePersonal: 'Personal',
    typeCompensatory: 'Comp time',
    typeSick: 'Sick',
    typeMarriage: 'Marriage',
    flowOrdinary: 'Leave — standard',
    flowExclusive: 'Leave — exclusive gateway',
    flowParallel: 'Leave — parallel gateway',
    flowCountersign: 'Leave — countersign',
    flowParallelCountersign: 'Leave — parallel countersign',
    flowMixed: 'Leave — mixed gateway',
    formFlowCode: 'Process definition',
    formFlowCodePh: 'Select process',
    leaveTypePh: 'Leave type',
    leaveTime: 'Period',
    leaveTimeStartPh: 'Start',
    leaveTimeEndPh: 'End',
    remarkPh: 'Reason',
    validationId: 'ID is required',
    validationLeaveType: 'Leave type is required',
    validationLeaveTime: 'Period is required',
    validationLeaveDays: 'Days is required',
    errLeaveTimeRequired: 'Select leave period',
    draftSaved: 'Draft saved',
    businessTitle: 'Leave request',
    deleteConfirm: 'Delete leave id "{id}"?'
  },
  /** Workflow · Shared process UI components */
  workflowProcessComponents: {
    messageNotify: 'Notifications',
    siteMail: 'In-app',
    email: 'Email',
    sms: 'SMS',
    attachment: 'Attachment',
    copyTo: 'CC',
    nextApprovers: 'Next approvers',
    nodeBracket: '[{name}]: ',
    selectApproverPh: 'Select approver',
    choose: 'Pick',
    approvalComment: 'Comment',
    submit: 'Submit',
    delegate: 'Delegate',
    transfer: 'Transfer',
    addSign: 'Add signer',
    subSign: 'Remove signer',
    terminate: 'Terminate',
    back: 'Send back',
    rejectTitle: 'Reject',
    rejectNode: 'Target node',
    selectPh: 'Select',
    removeSignTitle: 'Remove signers',
    deleteRow: 'Delete',
    approvalRecordTitle: 'Approval history',
    tabFlowChart: 'Diagram',
    tabApprovalInfo: 'Details',
    runDuration: 'Duration',
    attachmentBtn: 'Files',
    attachmentName: 'File name',
    download: 'Download',
    processIntervention: 'Intervene',
    descNodeCode: 'Node code',
    descInstanceId: 'Instance ID',
    descVersion: 'Version',
    descBusinessId: 'Business ID',
    descStartTime: 'Started at',
    confirmBackApplicant: 'Reject back to applicant?',
    selectApproverWarn: 'Select an approver.',
    selectUserWarn: 'Select a user.',
    confirmTerminate: 'Terminate this task?',
    noSelectableUser: 'No assignees available. Contact an admin.',
    msgTypeRequired: 'Choose a notification channel',
    msgContent: 'Message',
    msgContentRequired: 'Enter message content',
    draft: 'Save draft',
    submitForm: 'Submit',
    approve: 'Approve',
    flowProgress: 'Progress',
    backNav: 'Back'
  },
  /** RPM · shared RPM list UI strings */
  rpmCommon: {
    filterProjectOptional: 'Filter by project (optional; empty = all in your permission scope)',
    ownerProject: 'Project',
    validationProjectRequired: 'Please select a project'
  },
  /** RPM · project status request page */
  rpmStatusRequest: {
    title: 'Project status change request',
    projectPlaceholder: 'Select a project (no draft/closed/archived; target cannot be Preparing/Approving)',
    alert:
      'Any non-draft and non-closed/non-archived project can apply (including preparing/approving/changing). Target status cannot be "Preparing" or "Approving". Only one pending request is allowed each time; approval is handled by the research admin and written to project status history after approval.',
    portfolioOverviewHint:
      'Without a selected project, the table lists status change requests across projects within the same scope as the dropdown above. Filter by project to focus on that project. Use Process traces to review status and approvals.',
    goProjectManage: 'Go to project management',
    goProcessTrace: 'Go to process traces',
    submitApply: 'Submit request',
    emptySelectProject: 'Please select a project first',
    targetStatus: 'Target status',
    fromStatus: 'Original status snapshot',
    applyReason: 'Reason',
    requestStatus: 'Request status',
    statusSubmitted: 'Pending',
    statusApproved: 'Approved',
    statusRejected: 'Rejected',
    submitTime: 'Submitted at',
    actions: 'Actions',
    submitDialogTitle: 'Submit status change request',
    targetStatusPlaceholder: 'Select a valid target for current status (excluding Preparing/Approving)',
    approveDialogTitle: 'Status change approval',
    conclusion: 'Decision',
    pass: 'Approve',
    reject: 'Reject',
    approveRemark: 'Approval remark',
    validationTargetStatus: 'Please select target status',
    validationApplyReason: 'Please enter request reason',
    submitSuccess: 'Submitted successfully',
    approveSuccess: 'Processed successfully'
  },
  /** RPM · project milestone page */
  rpmMilestone: {
    title: 'Project progress and milestones',
    projectPlaceholder: 'Select project',
    detailPage: 'Open project progress detail page',
    alert:
      'Used for process traceability: during in-research stage, you can register reports, mid-term checks, and closure materials. After project closure or archival, milestone records can still be supplemented and corrected for follow-up filing and retrieval.',
    portfolioOverviewHint:
      'Without a selected project, the table shows a cross-project view within your readable in-research scope. After filtering a project, use the header overview and “Open project progress detail page” for single-project detail and closure-related actions.',
    goPeriodRecord: 'Go to monthly / phase report',
    goProjectManage: 'Go to project management',
    overviewTitle: 'Progress overview',
    totalNodes: 'Total nodes',
    completed: 'Completed',
    overdue: 'Overdue (unfinished)',
    finalClosureCompleted: 'Closure-type nodes completed',
    yes: 'Yes',
    no: 'No',
    name: 'Name',
    namePlaceholder: 'Keyword',
    nodeType: 'Node type',
    reportPeriod: 'Report period',
    reportPeriodPlaceholder: 'e.g. 2024-03',
    status: 'Status',
    emptySelectProject: 'Please select a project first',
    nameColumn: 'Milestone / material name',
    planDate: 'Planned date',
    actualDate: 'Actual date',
    material: 'Materials',
    externalLink: 'Link',
    dialogAdd: 'Add progress record',
    dialogEdit: 'Edit progress record',
    nodeTypePlaceholder: 'Optional, for categorized retrieval',
    nameInputPlaceholder: 'e.g. Monthly report of 2024-03, mid-term acceptance form',
    reportPeriodTerm: 'Report period / term',
    reportPeriodInputPlaceholder: 'e.g. 2024-03, 2024-W12, 2024-H1',
    description: 'Description',
    descriptionPlaceholder: 'Main content, recipient, approval results, etc.',
    planDatePlaceholder: 'Planned submission or milestone date',
    actualDatePlaceholder: 'Fill when status is "Completed"',
    completionNote: 'Completion note',
    documentUrl: 'Document link',
    documentUrlPlaceholder: 'Optional: cloud drive, /wiki, policy repository, etc.',
    sortOrder: 'Sort order',
    validationNameRequired: 'Name is required',
    validationUrlMax: 'URL length must not exceed 500',
    addSuccess: 'Added successfully',
    updateSuccess: 'Updated successfully',
    deleteSuccess: 'Deleted successfully',
    deleteConfirm: 'Are you sure you want to delete?'
  },
  /** RPM · project milestone detail page */
  rpmMilestoneDetail: {
    missingProjectId: 'Missing projectId. Please enter from Project Management or Project Milestones.',
    missingProjectIdHint:
      'This page shows milestone records and closure-related actions for one project. Use ?projectId=<id> in the URL, open a project from Project Management, or pick a project in Project progress & milestones and use “Open project progress detail page”.',
    goMilestoneList: 'Go to project progress and milestones',
    backProjectManage: 'Back to Project Management',
    editMilestones: 'Maintain milestone records',
    projectBasicInfo: 'Project basic info',
    planPeriod: 'Planned period',
    approvePassTime: 'Approval passed at',
    milestoneRecords: 'Milestone and progress records',
    has: 'Yes',
    closureTitle: 'Closure request (project completion)',
    beforeApplyConfirm: 'Please confirm before applying',
    closureRule1: 'All milestones are registered in Project Milestones and completed (all statuses are Completed).',
    closureRule2: 'At least one completed milestone of type "Final Closure / Acceptance Report".',
    closureRule3: 'Achievement records are not empty, and executed budget does not exceed project budget.',
    closureRule4: 'In Project Materials, upload both Acceptance Material List and Technology Novelty Search Report (at least one each).',
    applyClosure: 'Apply for project closure',
    afterClosureNote: 'After-closure notes',
    afterClosureStatusDesc: 'This project is no longer In Progress. Milestones are read-only; use management workflow for changes.',
    recordDetailTitle: 'Milestone record detail',
    noAttachment: 'No attachments',
    hintNeedFinalClosureMilestone: 'No completed milestone of type "Final Closure / Acceptance Report" is detected yet. Please add one first.',
    missingProjectIdFromMilestone: 'Missing project parameter. Please enter from Project Milestones.',
    hintNeedMilestoneAndMaterials:
      'Closure prerequisites are not met yet (final closure milestone and project materials). Please complete them first.',
    missingDocTypes: 'Before closure, please configure these types in Project Material Types: {codes} (or run backfill script first).',
    missingUploadedMaterials: 'Required uploads not detected in Project Materials: {labels} (at least one each).',
    confirmClosureHtml:
      'Confirm to start <strong>project closure</strong>? The system will verify milestones, achievements, budget, and <strong>project materials</strong> (Acceptance Material List and Technology Novelty Search Report, at least one each). If passed, the project will be marked as completed.',
    closureSubmitSuccess: 'Closure request submitted. Project is marked completed.'
  },
  /** RPM · project budget */
  rpmBudget: {
    title: 'Project budget',
    projectPlaceholder: 'Select in-research project',
    overviewTitle: 'Funding overview',
    selectedVersion: 'Selected version',
    versionPrefix: 'v',
    budgetStatus: 'Budget status',
    totalAmountYuan: 'Total budget (yuan)',
    itemAmountSumYuan: 'Item sum (yuan)',
    executedAmountYuan: 'Executed (yuan)',
    executionRate: 'Execution rate',
    exportCollection: 'Export collection',
    emptySelectProject: 'Please select an in-research project first',
    versionNo: 'Version',
    budgetName: 'Budget name',
    totalAmountYuanShort: 'Total (yuan)',
    dialogAdd: 'Add budget',
    dialogEdit: 'Edit budget',
    validationBudgetNameRequired: 'Budget name is required',
    goBudgetManage: 'Go to funding dashboard',
    goProjectBudget: 'Go to project budget',
    actionSubmit: 'Submit version',
    actionLock: 'Lock version',
    actionRevise: 'Revise (new draft)',
    confirmSubmit: 'Submit this budget version? After submission, edit line items only while still in draft—complete details before submitting.',
    confirmLock: 'Lock this budget version? It becomes the baseline for execution and collection reports; changes require "Revise".',
    confirmRevise: 'Create a new draft copied from this locked version? The locked version will be marked obsolete.',
    submitSuccess: 'Budget version submitted',
    lockSuccess: 'Budget version locked',
    reviseSuccess: 'Revision draft created',
    statusReadonlyHint: 'Budget status is managed by the version workflow and cannot be edited manually',
    hrLeaderTitle: 'HR master data · Leader',
    hrLeaderMatched: 'Matched',
    hrLeaderMismatch: 'Needs sync',
    hrProjectLeader: 'Project leader: ',
    hrMasterLeader: 'HR master: ',
    hrLeaderSync: 'Sync leader',
    hrLeaderSyncSuccess: 'Leader sync completed'
  },
  /** RPM · project budget items */
  rpmBudgetItem: {
    title: 'Budget details · Research project budget table',
    budgetVersionPlaceholder: 'Select budget version',
    saveBudgetTable: 'Save budget table',
    emptySelectProjectAndBudget: 'Please select a project and budget header first',
    portfolioBrowseTitle: 'Recent budget versions (cross-project; pick one to edit line items)',
    portfolioBrowseEmpty: 'No recent budget versions to show. Create versions under Project Budget first, or filter a project to edit the detail table.',
    openItemEditor: 'Edit items',
    descriptionHtml:
      'Amounts are entered in ten-thousand yuan (consistent with the project application form). You can disable an entire major block (set to zero), or multi-select budget items to fill (including "Other"); if none selected, all items in the block are shown. "Other" rows allow custom subject names. Parent rows are auto-summed from child rows and are read-only. After saving, the budget header total is mapped from expense subtotal in yuan (excluding grant section I and parent summary rows).',
    enableMajor: 'Enable this major',
    disableMajor: 'Disable this major',
    childSelectPlaceholder: 'Select multiple budget items (empty means all in this major)',
    index: 'No.',
    subjectName: 'Budget item',
    amountWan: 'Amount (10k yuan)',
    budgetBasis: 'Budget basis',
    optional: 'Optional',
    expenseTotalPrefix: 'Expense subtotal (10k yuan, excluding grants): ',
    expenseTotalMiddle: '; mapped header total: ',
    expenseTotalShort: 'Expense subtotal',
    yuan: 'yuan',
    grantTotalPrefix: 'Grant subtotal (10k yuan): ',
    saveSuccess: 'Saved successfully'
  },
  /** RPM · achievement registry */
  rpmAchievement: {
    title: 'Achievement registry',
    summaryTitle: 'Achievement summary',
    totalCount: 'Total',
    exportCollection: 'Export collection',
    goCollection: 'Achievement collection',
    achvTitle: 'Achievement title',
    achvType: 'Type',
    achvNo: 'Registration No. / Code',
    achvNoShort: 'Registration No.',
    publishDate: 'Publish date',
    achvLevel: 'Level',
    publishOrg: 'Publisher / Awarding organization',
    authors: 'Authors',
    validationTypeRequired: 'Type is required',
    validationTitleRequired: 'Title is required',
    dialogAdd: 'Add achievement',
    dialogEdit: 'Edit achievement'
  },
  /** RPM · project materials */
  rpmProjectFile: {
    title: 'Project materials',
    projectPlaceholder: 'Select project',
    portfolioOverviewHint:
      'Without a selected project, the table lists materials across projects within your readable in-research scope. After filtering, rows and uploads default to that project. Use Process traces for a timeline of changes and approvals.',
    goProjectManage: 'Go to project management',
    goProcessTrace: 'Go to process traces',
    uploadMaterial: 'Upload material',
    emptySelectProject: 'Please select a project first',
    docType: 'Material type',
    fileName: 'File name',
    file: 'File',
    downloadOpen: 'Download/Open',
    uploadTime: 'Uploaded at',
    fileNameDesc: 'File name note',
    fileNameDescPh: 'Optional, default can be inferred from uploaded file',
    validationDocTypeRequired: 'Please select material type',
    validationUploadRequired: 'Please upload a file',
    dialogAdd: 'Upload project material',
    dialogEdit: 'Edit project material',
    uploadSuccess: 'Uploaded successfully',
    deleteConfirm: 'Confirm delete this material record?',
    phase: {
      APPLY: 'Project setup',
      EXECUTE: 'Execution',
      ACCEPTANCE: 'Acceptance & closure',
      COMMON: 'Common',
      OTHER: 'Uncategorized'
    }
  },
  /** RPM · monthly/phase report */
  rpmPeriodRecord: {
    title: 'Monthly / phase report',
    alert:
      'Project dropdown includes non-closed projects such as Preparing, Pending Approval, In Progress, Suspended, and Pending Acceptance; completed/closed/archived projects are excluded.',
    portfolioOverviewHint:
      'Without a selected project, the table aggregates records across projects within the same scope as the dropdown above. After filtering a project, the list focuses on that project.',
    goMilestone: 'Go to project progress and milestones',
    goProjectManage: 'Go to project management',
    addRecord: 'Add report',
    type: 'Type',
    recordMode: 'Report mode',
    bizYearMonth: 'Year-Month',
    bizYearMonthPlaceholder: 'Select month',
    phaseName: 'Phase name',
    phaseNamePlaceholder: 'e.g. Mid-term review, annual summary',
    reportDate: 'Report date',
    optional: 'Optional',
    progressSummary: 'Progress summary',
    createTime: 'Created at',
    progressAndIssues: 'Progress and issues',
    progressPlaceholder: 'Stage achievements, issues, and next-step plan',
    equipmentUsage: 'Equipment usage',
    personnelNote: 'Personnel input notes',
    validationRecordModeRequired: 'Please select report mode',
    validationBizYearMonthRequired: 'Please select year-month',
    validationPhaseNameRequired: 'Please enter phase name',
    dialogAdd: 'Add report',
    dialogEdit: 'Edit report',
    deleteConfirm: 'Confirm delete this report record?',
    projectNotInScopeWarn: 'This project is out of reporting scope (usually closed or archived). Please select an in-research project from the list.',
    detailTabPersonnel: 'Personnel hours',
    detailTabEquipment: 'Equipment usage',
    personName: 'Name',
    roleTitle: 'Role / title',
    workHours: 'Hours',
    workContent: 'Work summary',
    equipmentName: 'Equipment name',
    usageHours: 'Usage hours',
    usageDesc: 'Usage description',
    addPersonnelLine: 'Add personnel row',
    addEquipmentLine: 'Add equipment row',
    lineActions: 'Actions',
    goTimesheetReport: 'Go to timesheet report'
  },
  /** RPM · timesheet report (RPM-EPIC-TIME) */
  rpmTimesheetReport: {
    title: 'Timesheet report',
    portfolioHint:
      'Without a selected project, hours aggregate across in-scope non-closed projects. Select a project to focus on one.',
    monthBegin: 'Month from',
    monthEnd: 'Month to',
    monthBeginPlaceholder: 'Start YYYY-MM',
    monthEndPlaceholder: 'End YYYY-MM',
    personName: 'Person name',
    personNamePlaceholder: 'Fuzzy match',
    metricTotalHours: 'Total hours',
    metricPersonCount: 'People involved',
    metricLineCount: 'Detail rows',
    export: 'Export Excel',
    goPeriodRecord: 'Go to monthly/phase report',
    goProjectManage: 'Go to project management'
  },
  /** RPM · budget execution */
  rpmBudgetExecution: {
    title: 'Budget execution',
    occurDate: 'Occurrence date',
    amountYuan: 'Amount (yuan)',
    occurAmount: 'Amount',
    linkedBudget: 'Linked budget',
    linkedBudgetPlaceholder: 'Select budget version first (optional)',
    budgetItem: 'Budget item',
    budgetItemPlaceholder: 'Select item under the chosen budget (optional)',
    budgetItemExecutableHint: 'Only executable leaf subjects are listed (excludes parent category totals and grant lines)',
    voucherNo: 'Voucher No.',
    summary: 'Summary',
    detailFallback: 'Detail',
    validationAmountRequired: 'Amount is required',
    validationDateRequired: 'Date is required',
    goBudgetItem: 'Go to budget details',
    dialogAdd: 'Add budget execution',
    dialogEdit: 'Edit budget execution'
  },
  /** RPM · budget domain business error codes (5202xx) */
  rpmBudgetError: {
    itemParentLineMutation:
      'Parent expense category amounts are rolled up from child lines. Save the full budget table; do not submit parent lines individually.',
    itemAmountInvalid: 'Budget amount is required and cannot be less than 0',
    itemNotFound: 'Budget line item not found',
    budgetNotFound: 'Budget record not found',
    itemTemplateRowDeleteForbidden: 'Standard template budget rows cannot be deleted',
    itemStaleOrMissing: 'Budget line item is missing or changed. Refresh and try again.',
    itemIllegalSubjectCode: 'Invalid budget subject code',
    itemNegativeAmount: 'Budget amount cannot be negative',
    itemDeletePartialMissing: 'Some budget line items are missing or already deleted',
    executionNotFound: 'Budget execution record not found',
    executionDeletePartialMissing: 'Some budget execution records are missing or already deleted',
    executionAmountInvalid: 'Execution amount must be greater than 0',
    executionOccurDateRequired: 'Occurrence date is required',
    executionBudgetItemNotFound: 'Linked budget line item not found',
    executionItemProjectMismatch: 'The linked budget line item does not belong to this project',
    executionItemBalanceExceeded: 'Cumulative execution exceeds the budget line limit; insufficient remaining balance',
    budgetDeletePartialMissing: 'Some budget records are missing or already deleted',
    budgetStatusInvalid: 'Invalid budget status',
    applyBudgetLocked: 'This application budget version is locked and cannot be edited',
    applyBudgetItemsEmpty: 'Budget line items cannot be empty',
    applyBudgetDuplicateSubject: 'Duplicate budget subject code',
    applyBudgetTemplateIncomplete: 'Budget lines are missing template subjects. Refresh the page and try again.',
    applyBudgetTemplateMissing: 'Budget lines are missing a required template subject',
    budgetNotDraft: 'Only draft budget versions can be edited',
    budgetTransitionInvalid: 'This operation is not allowed in the current budget status',
    budgetSubmitItemsEmpty: 'Submit requires at least one budget line item',
    budgetReviseNotLocked: 'Only locked versions can be revised into a new draft',
    budgetDraftAlreadyExists: 'This project already has a draft budget version. Resolve it before creating or revising.',
    budgetNotDraftForDelete: 'Only draft budget versions can be deleted',
    hrProviderUnavailable: 'HR master data provider is unavailable; check rpm.hr configuration',
    hrLeaderNotResolved: 'HR master data did not resolve a project leader'
  },
  /** RPM · milestone business error codes (5203xx) */
  rpmApplyFormError: {
    unsupportedFormat: 'Unsupported application form format; please upload doc, docx or pdf',
    parseFailed: 'Application form recognition failed; enter manually or upload Word/PDF form'
  },
  rpmMilestoneError: {
    notFound: 'Milestone not found',
    deletePartialMissing: 'Some milestone records are missing or already deleted',
    actualBeforePlan: 'Actual completion date cannot be earlier than the planned date',
    statusInvalid: 'Milestone status must be 0, 1, 2, or 3',
    completedRequiresActualDate: 'Actual completion date is required when status is completed',
    actualDateOnlyWhenCompleted: 'Actual completion date is only allowed when status is completed'
  },
  /** RPM · achievement business error codes (5204xx) */
  rpmAchievementError: {
    projectIdRequired: 'Project ID is required',
    notFound: 'Achievement record not found',
    deletePartialMissing: 'Some achievement records are missing or already deleted',
    typeRequired: 'Achievement type is required',
    typeInvalid: 'Invalid achievement type. Use: PAPER/PATENT/SOFTWARE_COPYRIGHT/BOOK/AWARD/STANDARD/OTHER',
    publishDateFuture: 'Achievement date cannot be later than today'
  },
  /** RPM · monthly/phase report business error codes (5205xx) */
  rpmPeriodRecordError: {
    notFound: 'Report record not found',
    deletePartialMissing: 'Some report records are missing or already deleted',
    monthlyYearMonthRequired: 'Monthly report requires year-month (YYYY-MM)',
    monthlyYearMonthFormatInvalid: 'Year-month format must be YYYY-MM',
    phaseNameRequired: 'Phase report requires a phase name',
    recordModeInvalid: 'Invalid report type. Only MONTHLY or PHASE is supported',
    monthlyDuplicate: 'A monthly report for this calendar month already exists for this project',
    personNameRequired: 'Person name is required',
    workHoursInvalid: 'Work hours must be greater than 0',
    equipmentNameRequired: 'Equipment name is required',
    usageHoursInvalid: 'Equipment usage hours must be greater than 0 when provided'
  },
  rpmProjectFileError: {
    notFound: 'Attachment not found',
    deletePartialMissing: 'Some attachments are missing or already deleted',
    docTypeInvalid: 'Document type is invalid or disabled'
  },
  rpmProjectGuardError: {
    notInProgress: 'Project is not in progress; in-research operations are not allowed',
    inResearchReadForbidden: 'Project status does not allow viewing in-research data',
    inResearchWriteForbidden: 'Project is closed; in-research data cannot be created or modified',
    statusRequestDraft: 'Draft projects cannot submit status change requests',
    statusRequestTerminal: 'Closed or archived projects cannot submit status change requests',
    statusApplyStale: 'Project status has changed; refresh and review again',
    statusTransitionInvalid: 'This status transition is not allowed',
    applyBudgetReadCompleted: 'Closed projects cannot view apply-phase budget',
    applyBudgetReadStage: 'Apply budget is only available for preparing, approving, or in-progress projects',
    applyBudgetWriteFormal: 'Apply budget cannot be edited after formal application',
    projectFileWriteForbidden: 'Closed or archived projects cannot upload or modify project files'
  },
  rpmProjectLifecycleError: {
    closureSubmitterForbidden:
      'Only project leader, creator, department manager, or RPM admin can submit closure requests',
    closureDocTypeMissing: 'Configure required document types before submitting closure',
    closureFilesMissing: 'Upload required project files before submitting closure',
    infoWriteCompleted: 'Closed projects cannot be edited',
    infoWriteFormal: 'After formal application, withdraw or use change workflow before editing',
    projectCategoryInvalid: 'Project category must be A, B, C, or O (Other)',
    deleteForbidden: 'No permission to delete selected projects or data is missing',
    deleteDraftOnly: 'Only draft projects can be deleted',
    preApplyCompleted: 'Closed projects cannot submit pre-application again',
    preApplyDraftOnly: 'Only draft projects can submit pre-application',
    formalApplyCompleted: 'Closed projects cannot submit formal application again',
    formalApplyPreRequired: 'Complete pre-application before submitting formal application',
    completeInProgressOnly: 'Only in-progress projects can request completion',
    completeMilestoneMissing: 'Project has no milestones; completion is not allowed',
    completeMilestoneIncomplete: 'Unfinished milestones exist; completion is not allowed',
    completeClosureMilestoneRequired: 'Complete a FINAL_CLOSURE milestone before requesting completion',
    completeAchievementEmpty: 'Project has no achievements; completion is not allowed',
    completeBudgetExceeded: 'Total budget execution exceeds project budget; completion is not allowed',
    approvalFlowStartFailed: 'Failed to start project approval workflow; check flow definition'
  },
  rpmApprovalError: {
    onlySubmittedCanApprove: 'Only pending requests can be processed',
    statusSnapshotMismatch: 'Project status no longer matches the request snapshot',
    changeSnapshotMismatch: 'Project fields no longer match the change request snapshot',
    statusTargetForbidden: 'Cannot request PREPARING or APPROVING status',
    statusTransitionNotAllowed: 'This status transition is not allowed',
    statusPendingExists: 'A pending status change request already exists',
    changePendingExists: 'A pending field change request already exists',
    changeNoEffectiveDiff: 'No effective field changes detected',
    projectNotFound: 'Project not found',
    requestNotFound: 'Request not found',
    notLoggedIn: 'Not logged in',
    projectNotInApprovalStage: 'Project is not in an approvable stage',
    roleCannotApprovePre: 'Your role cannot approve pre-application projects',
    roleCannotApproveFormal: 'Your role cannot approve formal application projects',
    approveResultInvalid: 'Approval result must be PASS or REJECT',
    approvalDetailForbidden: 'No permission to view approval details',
    formalApprovalDetailForbidden: 'No permission to view formal application approval details',
    applyStatusParamInvalid: 'Invalid apply stage filter parameter',
    approveStatusParamInvalid: 'Approval status filter must be PENDING, APPROVED, or REJECTED',
    projectNotInApprovalList: 'Project is not in the approval list scope',
    projectNoGenerateFailed: 'Failed to generate project number; try again later',
    statusSubmitterForbidden: 'Only project leader, creator, manager, or RPM admin can submit status changes',
    changeSubmitterForbidden: 'Only project leader, creator, manager, or RPM admin can submit field changes',
    statusFlowStartFailed: 'Failed to start status change workflow; check flow definition',
    changeFlowStartFailed: 'Failed to start field change workflow; check flow definition',
    manualApprovalForbiddenByFlow: 'This request is linked to workflow; use task center',
    changeSnapshotParseFailed: 'Failed to parse change snapshot',
    statusChangeApproveForbidden: 'Only RPM admin can approve status change requests',
    changeApproveForbidden: 'Only RPM admin can approve field change requests'
  },
  rpmApplyConfigError: {
    planNotFound: 'Apply plan not found',
    planDeleteReferenced: 'Apply plan is referenced by projects and cannot be deleted',
    planPublishStatusInvalid: 'Only draft or disabled plans can be published',
    planPublishWindowRequired: 'Configure apply window before publishing',
    planCloseStatusInvalid: 'Only published plans can be closed',
    planDisableStatusInvalid: 'Only draft or published plans can be disabled',
    planReopenStatusInvalid: 'Only disabled plans can be reopened as draft',
    planCategoryInvalid: 'Project category must be A, B, C, or O (Other)',
    planEndBeforeStart: 'Apply end time cannot be before start time',
    planCodeDuplicate: 'Plan code already exists',
    ruleNotFound: 'Apply rule not found',
    ruleCheckTypeInvalid: 'Invalid validation check type',
    ruleCategoryRequired: 'Project category is required',
    ruleStageRequired: 'Apply stage is required',
    ruleCodeDuplicate: 'Rule code already exists',
    ruleCategoryInvalid: 'Project category must be A, B, C, or O (Other)',
    ruleStageInvalid: 'Apply stage must be pre-application or formal application',
    validationPlanNotSelected: 'Select and save an apply plan before submitting',
    validationPlanMissing: 'Apply plan not found or deleted',
    validationFailed: 'Apply validation failed; see validation logs'
  },
  /** RPM · project field change request */
  rpmChangeRequest: {
    title: 'Project field change request',
    projectPlaceholder: 'Select project (includes pending approval; submission still follows in-research rules)',
    alert:
      'Used to submit field-level change requests (total budget, leader, undertaking department, planned end date, progress plan). After approval, project fields are updated automatically and recorded in change history.',
    portfolioOverviewHint:
      'Without a selected project, the table lists field change requests across projects within your readable in-research scope. Filter by project to focus on that project. Use Process traces to review the approval timeline.',
    goProjectManage: 'Go to project management',
    goProcessTrace: 'Go to process traces',
    submitApply: 'Submit request',
    changeTitle: 'Title',
    changedFields: 'Changed fields',
    applyReason: 'Reason',
    requestStatus: 'Request status',
    statusApproving: 'Pending',
    statusApproved: 'Approved',
    statusRejected: 'Rejected',
    submitTime: 'Submitted at',
    submitDialogTitle: 'Submit field change request',
    selectLeaderBtn: 'Pick leader across departments',
    recentDepts: 'Recent departments',
    targetLeaderUserId: 'Target leader',
    targetUndertakingDeptId: 'Target undertaking department',
    targetPlanEndDate: 'Target planned end date',
    targetTotalBudgetAmount: 'Target total budget (yuan)',
    targetProgressPlan: 'Target progress plan',
    approveDialogTitle: 'Field change approval',
    detailDialogTitle: 'Request details',
    beforeSnapshot: 'Before snapshot',
    afterSnapshot: 'After snapshot',
    close: 'Close'
  },
  /** RPM · project process traces */
  rpmProcessTrace: {
    title: 'Project process traces',
    statusLog: 'Structured history',
    approvalTrace: 'Approval trace',
    workflowTask: 'Workflow node',
    pendingAssignee: 'Pending assignee: ',
    viewFlowChart: 'View flow chart',
    flowChartTitle: 'Flow chart',
    flowInstancePlaceholder: 'Select flow instance',
    flowInstanceProject: 'Project main flow',
    flowInstanceStatusRequest: 'Status request {id}',
    flowInstanceChange: 'Field change {id}',
    flowInstanceTrace: 'Trace node {id}',
    operator: 'Operator: ',
    emptyData: 'No trace data',
    portfolioAlert:
      'Without a selected project, traces from all in-scope projects are merged (time-desc, default max 300 rows). Filter by project to narrow down.',
    goProjectManage: 'Go to project management',
    goProjectFile: 'Go to project materials',
    projectLabel: 'Project'
  },
  /** RPM · achievement collection */
  rpmAchievementCollection: {
    heroTitle: 'Achievement Collection',
    heroSubtitle: 'Unified summary by type, time, and ledger dimensions',
    title: 'Achievement collection',
    projectPlaceholder: 'Select project (formal approved: in-progress / completed / archived are viewable)',
    metricTotal: 'Total achievements',
    metricTotalDesc: 'Total registered achievements in current project',
    metricTypeCount: 'Achievement types',
    metricTypeCountDesc: 'Number of covered categories',
    metricLatestPublish: 'Latest publish date',
    metricLatestPublishDesc: 'Most recent achievement publish time',
    metricTotalDescPortfolio: 'Total achievements across in-scope projects you can read',
    metricTypeCountDescPortfolio: 'Number of achievement categories represented in that scope',
    metricLatestPublishDescPortfolio: 'Latest publish date among achievements with a publish date in scope',
    byTypeSummary: 'Summary by type',
    exportCollection: 'Export collection',
    goRegister: 'Go to achievement registry',
    goProjectManage: 'Go to project management',
    portfolioOverviewHint:
      'Without a selected project, metrics and the table aggregate achievements across your permission scope. Select a project for single-project export and drill-down.'
  },
  /** RPM · budget management dashboard */
  rpmBudgetManage: {
    heroTitle: 'Budget Control',
    heroSubtitle: 'Unified management for budget versions, execution collection, and funding traceability',
    title: 'Budget control',
    projectPlaceholder: 'Select project (formal approved: in-progress / completed / archived are viewable)',
    recentMonths: 'Recent {n} months',
    metricBudgetVersions: 'Budget versions',
    metricBudgetVersionsDesc: 'Recently opened and maintained budget versions',
    metricExecutionRecords: 'Execution records',
    metricExecutionRecordsDesc: 'Count of registered execution details',
    metricCurrentItemRows: 'Current version item rows',
    metricCurrentItemRowsDesc: 'Traceable detail rows in current version',
    overviewTitle: 'Funding overview (aligned with budget overview)',
    goBudget: 'Maintain budget versions',
    goBudgetItem: 'Maintain budget items',
    goBudgetExecution: 'Register budget execution',
    goProjectManage: 'Go to project management',
    exportBudgetCollection: 'Export budget collection',
    exportMonthlyCollection: 'Export monthly collection',
    recentBudgetVersions: 'Recent budget versions (latest 10)',
    recentExecutionSummary: 'Budget execution summary in recent {n} months (by occurrence date)',
    executedAmountYuan: 'Executed (yuan)',
    cumulativeExecutedAmountYuan: 'Cumulative executed (yuan)',
    yearCumulativeExecutedAmountYuan: 'YTD cumulative executed (yuan)',
    portfolioOverviewHint:
      'Without a selected project, counts and monthly rollups aggregate across your permission scope. Select a project for single-project overview and per-project exports.'
  },
  /** Common · User picker dialog */
  userSelect: {
    dialogTitle: 'Select users',
    deptNamePh: 'Department name',
    userName: 'Username',
    userNamePh: 'Username',
    phonenumber: 'Phone',
    phonenumberPh: 'Phone number',
    userId: 'User ID',
    nickName: 'Display name',
    dept: 'Department',
    status: 'Status',
    createTime: 'Created at'
  },
  /** Layout · UI density */
  sizeSelect: {
    large: 'Large',
    default: 'Default',
    small: 'Compact'
  },
  /** Layout · table toolbar */
  rightToolbar: {
    hideSearch: 'Hide search',
    showSearch: 'Show search',
    refresh: 'Refresh',
    columnToggle: 'Show / hide columns'
  },
  /** Layout · top bar */
  layout: {
    moreMenus: 'More'
  },
  /** Layout · language */
  langSelect: {
    zh: '简体中文',
    en: 'English',
    switchOk: 'Language updated.'
  },
  /** Common · Role picker dialog */
  roleSelect: {
    dialogTitle: 'Select roles',
    roleName: 'Role name',
    roleNamePh: 'Role name',
    roleKey: 'Permission key',
    roleKeyPh: 'Permission key',
    roleId: 'Role ID',
    roleSort: 'Order',
    status: 'Status',
    createTime: 'Created at'
  },
  /** Common · file / image upload widgets */
  upload: {
    chooseFile: 'Choose file',
    delete: 'Remove',
    tipStart: 'Upload',
    tipSizeLead: ' · Max size',
    tipTypeLead: ' · Types:',
    tipEnd: '.',
    errTypeFile: 'Invalid file type. Allowed: {types}.',
    errTypeImage: 'Invalid image type. Allowed: {types}.',
    errCommaName: 'File name cannot contain a comma.',
    errMaxSizeFile: 'File size cannot exceed {size} MB.',
    errMaxSizeImage: 'Image size cannot exceed {size} MB.',
    errMaxCount: 'You can upload at most {limit} file(s).',
    uploadingFile: 'Uploading…',
    uploadingImage: 'Uploading image…',
    failFile: 'Upload failed.',
    failImage: 'Image upload failed.',
    preview: 'Preview'
  },
  /** Common · icon picker */
  iconSelect: {
    pickPlaceholder: 'Choose an icon',
    searchPlaceholder: 'Search icons'
  },
  /** Common · rich text (Quill) */
  editor: {
    placeholder: 'Enter content…',
    imageInsertFail: 'Failed to insert image.',
    imageTypeInvalid: 'Invalid image format.',
    errMaxSize: 'File size cannot exceed {size} MB.',
    uploading: 'Uploading…',
    uploadFail: 'Upload failed.',
    tooltipLink: 'Enter link URL:',
    tooltipSave: 'Save',
    tooltipVideo: 'Enter video URL:',
    headerNormal: 'Normal',
    headerH1: 'Heading 1',
    headerH2: 'Heading 2',
    headerH3: 'Heading 3',
    headerH4: 'Heading 4',
    headerH5: 'Heading 5',
    headerH6: 'Heading 6',
    fontSans: 'Sans serif',
    fontSerif: 'Serif',
    fontMono: 'Monospace'
  }
};
