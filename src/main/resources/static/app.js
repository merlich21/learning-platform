'use strict';
const $ = id => document.getElementById(id);
let users = [], courses = [], current = null;
function node(tag, content, cls) {
  const e = document.createElement(tag); if (content != null) e.textContent = content; if (cls) e.className = cls; return e;
}
function append(parent, ...children) { parent.append(...children); return parent; }
function notice(message, error = false) {
  const box = $('notice'); box.className = error ? 'error' : 'success'; box.textContent = message; box.hidden = false;
}
async function api(path, method='GET', data) {
  const options = {method};
  if (data !== undefined) { options.headers = {'Content-Type':'application/json'}; options.body = JSON.stringify(data); }
  const response = await fetch('/api'+path, options);
  if (!response.ok) { let error; try { error = await response.json(); } catch (_) { error = {}; } throw new Error(error.message || 'HTTP '+response.status); }
  return response.status === 204 ? null : response.json();
}
async function run(fn) { try { await fn(); } catch (e) { notice(e.message, true); } }
function button(label, fn, quiet=false) { const b = node('button',label,quiet?'quiet':''); b.type='button'; b.onclick=()=>run(fn); return b; }
function me() { return users.find(u=>u.id===Number($('identity').value)); }
function role(r) { const u=me(); if(!u || u.role!==r) throw new Error('Выберите пользователя с ролью '+r); return u; }
function input(form, label, name, type='text', required=true) {
  const wrap=node('label',label), i=node(type==='textarea'?'textarea':'input'); if(type!=='textarea') i.type=type; i.name=name; i.required=required; wrap.append(i); form.append(wrap); return i;
}
function formBlock(parent, title, fields, submit) {
  const d=node('details'), form=node('form'); d.append(node('summary',title),form);
  fields.forEach(f=>input(form,...f)); form.append(node('button','Сохранить'));
  form.onsubmit=e=>{e.preventDefault();run(async()=>{await submit(Object.fromEntries(new FormData(form)));notice('Сохранено');});};parent.append(d);
}
async function refresh() {
  const selected=$('identity').value;
  [users,courses]=await Promise.all([api('/users'),api('/courses')]);
  $('identity').replaceChildren(new Option('Выберите пользователя',''),...users.map(u=>new Option(u.name+' · '+u.role,u.id)));
  $('identity').value=selected;
  const categories=await api('/categories'); $('category').replaceChildren(...categories.map(c=>new Option(c.name,c.id)));
  displayList(); if(current!=null) await showCourse(current); else await showPersonal();
}
function displayList() {
  $('courses').replaceChildren(...courses.map(c=>{const b=button(c.title,()=>showCourse(c.id),true);b.className='course-link'+(c.id===current?' active':'');return b;}));
  if(!courses.length) $('courses').append(node('p','Пока нет курсов.','muted'));
}
async function showPersonal() {
  const root=$('personal'); root.replaceChildren(); const u=me(); if(!u || u.role!=='STUDENT') return;
  const [enrollments,submissions,quizzes]=await Promise.all([api('/users/'+u.id+'/courses'),api('/users/'+u.id+'/assignments'),api('/users/'+u.id+'/quiz-results')]);
  const p=node('div',null,'panel'); p.append(node('h2','Мои результаты'));
  p.append(node('h3','Записи на курсы')); enrollments.forEach(e=>p.append(node('div',e.course+' — '+e.status,'record')));
  p.append(node('h3','Домашние задания')); submissions.forEach(s=>p.append(node('div','Задание #'+s.assignmentId+' · '+s.status+' · '+(s.score==null?'ожидает оценки':s.score+' баллов')+(s.feedback?'\n'+s.feedback:''),'record')));
  p.append(node('h3','Тесты')); quizzes.forEach(q=>p.append(node('div','Тест #'+q.quizId+' · правильных ответов: '+q.score,'record')));
  if(!enrollments.length&&!submissions.length&&!quizzes.length) p.append(node('p','Нет результатов.','muted')); root.append(p);
}
async function showCourse(id) {
  const d=await api('/courses/'+id); current=id; displayList(); const c=d.course,u=me(),root=$('course');root.replaceChildren();
  root.append(node('div',c.category+' · '+c.teacher,'meta'),node('h1',c.title),node('p',c.description||'Описание отсутствует.'));
  if(c.tags.length) root.append(node('p',c.tags.map(t=>t.name).join(' · '),'meta'));
  const owner=u&&u.role==='TEACHER'&&u.id===c.teacherId; const student=u&&u.role==='STUDENT'; const toolbar=node('div',null,'toolbar');
  if(student) {
    toolbar.append(button('Записаться',async()=>{await api('/courses/'+id+'/enroll?user='+u.id,'POST');notice('Вы записаны на курс');await showPersonal();}),
        button('Отписаться',async()=>{await api('/courses/'+id+'/enroll?user='+u.id,'DELETE');notice('Запись удалена');await showPersonal();},true));
  }
  if(owner) {
    toolbar.append(button('Студенты',async()=>{const list=await api('/courses/'+id+'/students');const area=$('enrollment-list');area.replaceChildren(node('h3','Студенты курса'));list.forEach(e=>{const row=node('div',e.student+' · '+e.status,'record');if(e.status==='ACTIVE')row.append(button('Завершить',async()=>{await api('/courses/'+id+'/complete?user='+e.userId+'&teacherId='+u.id,'PUT');notice('Курс завершён');await showCourse(id);}));area.append(row);});},true));
  }
  root.append(toolbar); const er=node('div');er.id='enrollment-list';root.append(er);
  if(owner) formBlock(root,'Добавить модуль',[['Название','title'],['Порядок (от 1)','orderIndex','number'],['Описание','description','textarea',false]],
    async x=>{await api('/courses/'+id+'/modules?teacherId='+u.id,'POST',{...x,orderIndex:Number(x.orderIndex)});await showCourse(id);});
  for (const m of d.modules) {
    const part=node('section',null,'module'); part.append(node('h2',m.orderIndex+'. '+m.title),node('p',m.description||'','muted'));
    if(owner) formBlock(part,'Добавить урок',[['Название','title'],['Материал','content','textarea']],async x=>{await api('/modules/'+m.id+'/lessons?teacherId='+u.id,'POST',x);await showCourse(id);});
    for(const l of m.lessons) {
      const lesson=node('article',null,'lesson');lesson.append(node('h3',l.title),node('p',l.content));
      if(l.videoUrl) lesson.append(node('p','Видео: '+l.videoUrl,'muted'));
      if(owner) formBlock(lesson,'Добавить задание',[['Название','title'],['Условие','description','textarea'],['Максимальный балл','maxScore','number']],async x=>{await api('/lessons/'+l.id+'/assignments?teacherId='+u.id,'POST',{...x,maxScore:Number(x.maxScore)});await showCourse(id);});
      for(const a of l.assignments) {
        const block=node('div',null,'assignment');block.append(node('h4',a.title),node('p',a.description),node('p','Максимум: '+a.maxScore+' баллов'+(a.dueDate?' · срок: '+a.dueDate:''),'meta'));
        if(student) formBlock(block,'Отправить решение',[['Ответ','content','textarea']],async x=>{await api('/assignments/'+a.id+'/submit','POST',{studentId:u.id,content:x.content});await showPersonal();});
        if(owner) block.append(button('Проверить решения',async()=>{
          const list=await api('/assignments/'+a.id+'/submissions?teacherId='+u.id), area=node('div'); block.append(area);
          if(!list.length) area.append(node('p','Нет решений.'));
          list.forEach(s=>{const item=node('div',s.student+' · '+s.content+' · '+s.status,'record');formBlock(item,'Выставить оценку',[['Балл','score','number'],['Комментарий','feedback','textarea',false]],async x=>{await api('/submissions/'+s.id+'/grade?teacherId='+u.id,'PUT',{score:Number(x.score),feedback:x.feedback,accepted:true});await showCourse(id);});area.append(item);});
        },true));
        lesson.append(block);
      }
      part.append(lesson);
    }
    if(m.quizId) part.append(button('Открыть тест',async()=>{const old=part.querySelector('.quiz-area'); if(old)old.remove(); await renderQuiz(part,m.quizId,student?u:null);},true));
    if(m.quizId&&owner) part.append(button('Результаты теста',async()=>{const list=await api('/quizzes/'+m.quizId+'/results?teacherId='+u.id);part.append(node('div',list.length?list.map(r=>r.student+': '+r.score+' правильных').join('\n'):'Нет результатов.','record'));},true));
    root.append(part);
  }
  await showPersonal();
}
async function renderQuiz(parent,id,student) {
  const q=await api('/quizzes/'+id);const form=node('form',null,'quiz-area');form.append(node('h3',q.title));
  if(q.timeLimit)form.append(node('p','Рекомендуемое время: '+q.timeLimit+' мин.','muted'));
  q.questions.forEach(x=>{const f=node('fieldset');f.append(node('legend',x.text));x.options.forEach(o=>{const label=node('label');const v=node('input');v.type=x.type==='SINGLE_CHOICE'?'radio':'checkbox';v.name=String(x.id);v.value=o.id;label.append(v,document.createTextNode(o.text));f.append(label);});form.append(f);});
  if(student){form.append(node('button','Завершить тест'));form.onsubmit=e=>{e.preventDefault();run(async()=>{const answers={};for(const [key,value] of new FormData(form))(answers[key]??=[]).push(Number(value));const result=await api('/quizzes/'+id+'/take','POST',{studentId:student.id,answers});notice('Верных ответов: '+result.score+' из '+q.questions.length);await showPersonal();});};}parent.append(form);
}
$('reload').onclick=()=>run(refresh);
$('identity').onchange=()=>run(async()=>{if(current!=null)await showCourse(current);else await showPersonal();});
$('user-form').onsubmit=e=>{e.preventDefault();run(async()=>{await api('/users','POST',Object.fromEntries(new FormData(e.target)));e.target.reset();await refresh();notice('Пользователь создан');});};
$('category-form').onsubmit=e=>{e.preventDefault();run(async()=>{await api('/categories','POST',Object.fromEntries(new FormData(e.target)));e.target.reset();await refresh();notice('Категория создана');});};
$('course-form').onsubmit=e=>{e.preventDefault();run(async()=>{const teacher=role('TEACHER'),x=Object.fromEntries(new FormData(e.target));const c=await api('/courses','POST',{...x,categoryId:Number(x.categoryId),teacherId:teacher.id});await refresh();await showCourse(c.id);notice('Курс создан');});};
run(refresh);
