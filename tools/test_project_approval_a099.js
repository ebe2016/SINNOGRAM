// Tests the actual Apps Script with an in-memory spreadsheet; no network or real records.
const fs = require('node:fs'), vm = require('node:vm'), assert = require('node:assert/strict');
const source = fs.readFileSync(__dirname + '/apps-script/ProjectSheets.gs', 'utf8');
const owner = 'owner@example.invalid', token = 'fictional-test-token';
const head = ['Assignment ID','Assignment status','Approval state','Admin decision','Approval evidence'];
const minutesHead = ['Thread ID','Minute','Date and time (EAT)','From','To','Message','Decision','Next actor','Saved by','Client ID'];
let who, log, minutes, failBatch, formulas, calls, lock, service;
function reset() {
  who = owner; log = [head.slice(),['DEMO-001','Proposed','Pending approval','Old note','Old evidence']];
  minutes = [minutesHead.slice()]; failBatch = false; formulas = new Set(); calls = []; lock = false; service = true;
}
reset();
const copy = x => JSON.parse(JSON.stringify(x));
const book = {
  getSheetByName(name) {
    const isLog = name === 'AI Assignment Log';
    if (!isLog && name !== 'Minutes') return null;
    const rows = () => isLog ? log : minutes;
    return {
      getSheetId: () => isLog ? 1 : 2, getLastColumn: () => rows()[0].length,
      getDataRange: () => ({ getDisplayValues: () => rows().map(r=>r.map(String)) }),
      getRange: (r,c) => ({
        getDisplayValue: () => rows()[r-1][c-1],
        getFormula: () => isLog && formulas.has(c) ? '=1' : ''
      })
    };
  }
};
function applyBatch(req, id) {
  assert.equal(id, 'fictional-sheet');
  calls.push(copy(req));
  if (failBatch) throw Error('injected atomic failure');
  let nextLog = copy(log), nextMinutes = copy(minutes);
  function val(x) { return x.userEnteredValue.numberValue ?? x.userEnteredValue.stringValue; }
  for (const r of req.requests) {
    if (r.updateCells) {
      const x = r.updateCells; assert.equal(x.start.sheetId,1);
      nextLog[x.start.rowIndex][x.start.columnIndex] = val(x.rows[0].values[0]);
    } else {
      assert(r.appendCells); assert.equal(r.appendCells.sheetId,2);
      nextMinutes.push(r.appendCells.rows[0].values.map(val));
    }
  }
  log = nextLog; minutes = nextMinutes;
}
const props = { getProperty(k) { return {TOKEN:token, OWNER_EMAIL:owner, MASTER_ID:'fictional-sheet'}[k]; } };
const ctx = vm.createContext({
  Session: {getActiveUser:()=>({getEmail:()=>who}),getEffectiveUser:()=>({getEmail:()=>owner})},
  PropertiesService:{ getScriptProperties:()=>props },
  SpreadsheetApp:{openById:()=>book,flush:()=>{}},
  LockService:{getScriptLock:()=>({waitLock:()=>{assert(!lock);lock=true},releaseLock:()=>{assert(lock);lock=false}})},
  Utilities:{formatDate:()=> '25 Dec 2026, 10:00'},
  ContentService:{MimeType:{JSON:'json'},createTextOutput:x=>({setMimeType:()=>x})},
  Sheets:{Spreadsheets:{batchUpdate:applyBatch}}
});
vm.runInContext(source,ctx);
ctx.directory_ = ()=>[{key:'DEMO',id:'fictional-sheet'}];
ctx.board_ = ()=>({ok:true,projects:[]});
function post(over={}) {
  const body={token,action:'minute',project:'DEMO',thread:'DEMO-001',kind:'Approved',client:'fixture-123',text:'=not a formula',next:'Claude',version:'TEST',expectedStatus:'Proposed',expectedApproval:'Pending approval',...over};
  return JSON.parse(ctx.doPost({postData:{contents:JSON.stringify(body)}}));
}
function reject(over={}) { const before=copy([log,minutes]); assert.equal(post(over).ok,false); assert.deepEqual(copy([log,minutes]),before); assert.equal(lock,false); }
function test(name,f){reset();f();console.log('PASS',name)}
test('anonymous token holder cannot approve or write an answer',()=>{who='';reject();reject({kind:'Answer'});assert.equal(calls.length,0);assert.equal(post({action:'board'}).canWrite,false)});
test('another Google user and client supplied email cannot authorize writes',()=>{who='other@example.invalid';reject({email:owner,owner:owner});assert.equal(calls.length,0)});
test('wrong token rejected even for owner',()=>{reject({token:'wrong'});assert.equal(calls.length,0)});
test('owner approval atomically appends one minute and updates all three cells',()=>{assert.equal(post().ok,true);assert.equal(calls.length,1);assert.equal(calls[0].requests.length,4);assert.equal(log[1][2],'Scope approved');assert(log[1][3].startsWith('Old note\n'));assert(log[1][4].startsWith('Old evidence\n'));assert.equal(minutes[1][5],'=not a formula');assert.equal(calls[0].requests[3].appendCells.rows[0].values[5].userEnteredValue.stringValue,'=not a formula');assert.equal(post().repeated,true);assert.equal(calls.length,1);reject({text:'changed retry'});});
test('injected atomic failure changes neither record; retry succeeds once',()=>{failBatch=true;reject();failBatch=false;assert.equal(post().ok,true);assert.equal(minutes.length,2);assert.equal(log[1][2],'Scope approved')});
test('stale status and approval are refused',()=>{log[1][2]='Scope approved';reject();assert.equal(calls.length,0)});
test('closed assignment cannot be accepted',()=>{log[1][1]='Completed';log[1][2]='Closed approved';reject({kind:'Accepted',expectedStatus:'Completed',expectedApproval:'Closed approved'});assert.equal(calls.length,0)});
test('completed approved assignment can be accepted',()=>{log[1][1]='Completed';log[1][2]='Scope approved';assert.equal(post({kind:'Accepted',expectedStatus:'Completed',expectedApproval:'Scope approved'}).ok,true);assert.equal(log[1][2],'Closed approved')});
test('blocked assignment cannot be approved by an unrelated button',()=>{log[1][1]='Blocked';log[1][2]='Scope approved';reject({expectedStatus:'Blocked',expectedApproval:'Scope approved'});assert.equal(calls.length,0)});
test('duplicate assignment IDs and formula cells fail closed',()=>{log.push(log[1].slice());reject();log.pop();formulas.add(4);reject();assert.equal(calls.length,0)});
test('historical inconsistent minute does not return false success',()=>{minutes.push(['DEMO-001',1,'25 Dec 2026, 10:00','Ismail','Claude','=not a formula','Approved','Claude','SINNOGRAM TEST','fixture-123']);reject();assert.equal(calls.length,0)});
test('missing Sheets API fails before a write',()=>{ctx.Sheets=undefined;reject();ctx.Sheets={Spreadsheets:{batchUpdate:applyBatch}}});
test('the checklist goes to its own project and only ticked rows are done',()=>{
  const rows=[['Project Checklist','','','','','','','',''],['Project','Milestone','Assignment','Who','Start','End','Done','Done on','Note'],
    ['SVT ERP','Demo','First','Claude','2026-01-01','2026-01-02','TRUE','2026-01-02','Live'],['Svt-erp','Demo','Second','Ismail','','','FALSE','',''],['OTHER','Demo','Third','Grok','','','','',''],['SVT ERP','Demo','','','','','','','']];
  const old=ctx.SpreadsheetApp;ctx.SpreadsheetApp={openById:()=>({getSheetByName:n=>n==='Project Checklist'?{getDataRange:()=>({getDisplayValues:()=>rows})}:null})};
  const got=copy(ctx.checklist_());ctx.SpreadsheetApp=old;
  assert.deepEqual(got.svterp.map(x=>[x.title,x.done]),[['First',true],['Second',false]]);assert.equal(got.other.length,1);
  ctx.SpreadsheetApp={openById:()=>({getSheetByName:()=>null})};assert.deepEqual(copy(ctx.checklist_()),{});ctx.SpreadsheetApp=old;});

test('a tick from the phone finishes only his own row, once, with the date',()=>{
  who='';const head=['Project','Milestone','Assignment','Who','Start','End','Done','Done on','Note'];
  const rows=[['Project Checklist'],head,['DEMO','M','Mine','Ismail','','','FALSE','',''],['DEMO','M','Theirs','Claude','','','FALSE','',''],['DEMO','M','Twice','Ismail','','','','',''],['DEMO','M','Twice','Ismail','','','','','']];
  let sets=0;const old=ctx.SpreadsheetApp,oldFormat=ctx.Utilities.formatDate;ctx.Utilities.formatDate=()=>'2026-12-25';
  ctx.SpreadsheetApp={openById:()=>({getSheetByName:n=>n==='Project Checklist'?{getDataRange:()=>({getDisplayValues:()=>rows.map(r=>r.map(String))}),getRange:(r,c)=>({setValue:v=>{sets++;rows[r-1][c-1]=v}})}:null}),flush:()=>{}};
  const send=o=>JSON.parse(ctx.doPost({postData:{contents:JSON.stringify({token,action:'tick',project:'DEMO',milestone:'M',...o})}}));
  assert.equal(send({title:'Theirs'}).ok,false);assert.equal(send({title:'Twice'}).ok,false);assert.equal(send({title:'Gone'}).ok,false);assert.equal(send({title:'Mine',token:'wrong'}).ok,false);assert.equal(send({title:'Mine',project:'NO'}).ok,false);assert.equal(sets,0);
  assert.equal(send({title:'Mine'}).ok,true);assert.deepEqual([rows[2][6],rows[2][7],sets],[true,'2026-12-25',2]);
  assert.equal(send({title:'Mine'}).repeated,true);assert.equal(sets,2);assert.equal(lock,false);
  assert.equal(post({action:'board'}).canTick,true);ctx.SpreadsheetApp=old;ctx.Utilities.formatDate=oldFormat;});
